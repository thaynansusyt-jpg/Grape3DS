// Copyright 2023-2026 Citra Emulator Project / Azahar Emulator Project
// Licensed under GPLv2 or any later version
// Refer to the misc/licenses/gplv2.txt file included.

package org.citra.citra_emu.features.cheats.ui

import android.annotation.SuppressLint
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.ViewGroup.MarginLayoutParams
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.divider.MaterialDividerItemDecoration
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import org.citra.citra_emu.R
import org.citra.citra_emu.databinding.FragmentCheatListBinding
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.constraintlayout.widget.ConstraintLayout
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.citra.citra_emu.features.cheats.model.CheatsViewModel
import org.citra.citra_emu.features.cheats.model.GrapeCheatDatabase
import org.citra.citra_emu.ui.main.MainActivity

class CheatListFragment : Fragment() {
    private var _binding: FragmentCheatListBinding? = null
    private val binding get() = _binding!!

    private val cheatsViewModel: CheatsViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCheatListBinding.inflate(layoutInflater)
        return binding.root
    }

    // This is using the correct scope, lint is just acting up
    @SuppressLint("UnsafeRepeatOnLifecycleDetector")
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.cheatList.adapter = CheatsAdapter(requireActivity(), cheatsViewModel)
        binding.cheatList.layoutManager = LinearLayoutManager(requireContext())
        binding.cheatList.addItemDecoration(
            MaterialDividerItemDecoration(
                requireContext(),
                MaterialDividerItemDecoration.VERTICAL
            )
        )

        viewLifecycleOwner.lifecycleScope.apply {
            launch {
                repeatOnLifecycle(Lifecycle.State.CREATED) {
                    cheatsViewModel.cheatAddedEvent.collect { position: Int? ->
                        position?.let {
                            binding.cheatList.apply {
                                post { (adapter as CheatsAdapter).notifyItemInserted(it) }
                            }
                        }
                    }
                }
            }
            launch {
                repeatOnLifecycle(Lifecycle.State.CREATED) {
                    cheatsViewModel.cheatChangedEvent.collect { position: Int? ->
                        position?.let {
                            binding.cheatList.apply {
                                post { (adapter as CheatsAdapter).notifyItemChanged(it) }
                            }
                        }
                    }
                }
            }
            launch {
                repeatOnLifecycle(Lifecycle.State.CREATED) {
                    cheatsViewModel.cheatDeletedEvent.collect { position: Int? ->
                        position?.let {
                            binding.cheatList.apply {
                                post { (adapter as CheatsAdapter).notifyItemRemoved(it) }
                            }
                        }
                    }
                }
            }
        }

        // Grape3DS v0.3: botao banco de cheats online por Title ID
        (binding.root as? ConstraintLayout)?.let { root ->
            val grapeBtn = Button(requireContext()).apply {
                text = "🍇 Buscar cheats"
                setBackgroundColor(android.graphics.Color.parseColor("#7B1FA2"))
                setTextColor(android.graphics.Color.WHITE)
                setOnClickListener { grapeBuscarCheats(this) }
            }
            root.addView(
                grapeBtn,
                ConstraintLayout.LayoutParams(
                    ConstraintLayout.LayoutParams.WRAP_CONTENT,
                    ConstraintLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    startToStart = ConstraintLayout.LayoutParams.PARENT_ID
                    bottomToBottom = ConstraintLayout.LayoutParams.PARENT_ID
                    setMargins(32, 0, 0, 32)
                }
            )
        }

        binding.fab.setOnClickListener {
            cheatsViewModel.startAddingCheat()
            cheatsViewModel.openDetailsView()
        }

        binding.toolbarCheatList.setNavigationOnClickListener {
            if (requireActivity() is MainActivity) {
                view.findNavController().popBackStack()
            } else {
                requireActivity().finish()
            }
        }

        setInsets()
    }

    private fun grapeBuscarCheats(button: Button) {
        val titleId = cheatsViewModel.grapeTitleIdHex()
        AlertDialog.Builder(requireContext())
            .setTitle("🍇 Banco de cheats")
            .setMessage(
                "Jogo identificado pelo Title ID:\n$titleId\n\n" +
                    "Buscar cheats desse jogo no Sharkive (FlagBrew), banco aberto da comunidade?\n\n" +
                    "Os cheats entram DESLIGADOS; ligue um por vez no interruptor. " +
                    "Cheat pode travar o jogo ou estragar o save, entao faca backup do save antes. " +
                    "Sem internet, usa o cache offline da ultima busca."
            )
            .setPositiveButton("Buscar") { _, _ ->
                button.isEnabled = false
                button.text = "🍇 Buscando..."
                viewLifecycleOwner.lifecycleScope.launch {
                    try {
                        val result = withContext(Dispatchers.IO) {
                            GrapeCheatDatabase.fetch(requireContext(), titleId)
                        }
                        val added = cheatsViewModel.importGrapeCheats(result.entries)
                        binding.cheatList.adapter?.notifyDataSetChanged()
                        val origem = if (result.fromCache) " (cache offline)" else ""
                        Toast.makeText(
                            requireContext(),
                            if (added > 0) {
                                "$added cheats adicionados$origem. Ligue no interruptor."
                            } else {
                                "Nenhum cheat novo: ja estavam aqui ou nenhum valido$origem."
                            },
                            Toast.LENGTH_LONG
                        ).show()
                    } catch (e: Exception) {
                        Toast.makeText(
                            requireContext(),
                            "Nenhum cheat achado para $titleId. " +
                                "Pode nao ter no banco, ou faltou internet sem cache.",
                            Toast.LENGTH_LONG
                        ).show()
                    } finally {
                        button.isEnabled = true
                        button.text = "🍇 Buscar cheats"
                    }
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun setInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(
            binding.root
        ) { _: View, windowInsets: WindowInsetsCompat ->
            val barInsets = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars())
            val cutoutInsets = windowInsets.getInsets(WindowInsetsCompat.Type.displayCutout())

            val leftInsets = barInsets.left + cutoutInsets.left
            val rightInsets = barInsets.right + cutoutInsets.right

            val mlpAppBar = binding.toolbarCheatList.layoutParams as MarginLayoutParams
            mlpAppBar.leftMargin = leftInsets
            mlpAppBar.rightMargin = rightInsets
            binding.toolbarCheatList.layoutParams = mlpAppBar

            binding.cheatList.updatePadding(
                left = leftInsets,
                right = rightInsets,
                bottom = barInsets.bottom +
                    resources.getDimensionPixelSize(R.dimen.spacing_fab_list)
            )

            val mlpFab = binding.fab.layoutParams as MarginLayoutParams
            val fabPadding = resources.getDimensionPixelSize(R.dimen.spacing_large)
            mlpFab.leftMargin = leftInsets + fabPadding
            mlpFab.bottomMargin = barInsets.bottom + fabPadding
            mlpFab.rightMargin = rightInsets + fabPadding
            binding.fab.layoutParams = mlpFab
            windowInsets
        }
    }
}
