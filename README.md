<p align="center">
  <img src="docs/grape-banner.svg" alt="Grape3DS — emulador de Nintendo 3DS para Android" width="100%">
</p>

<p align="center">
  <img alt="Versão" src="https://img.shields.io/badge/vers%C3%A3o-v0.3-7B1FA2?style=for-the-badge">
  <img alt="Plataforma" src="https://img.shields.io/badge/plataforma-Android-3DDC84?style=for-the-badge&logo=android&logoColor=white">
  <img alt="Licença" src="https://img.shields.io/badge/licen%C3%A7a-GPL--3.0-blue?style=for-the-badge">
  <img alt="Base" src="https://img.shields.io/badge/base-AzaharPlus-4A148C?style=for-the-badge">
  <img alt="Sem fins lucrativos" src="https://img.shields.io/badge/sem%20fins-lucrativos-FF8F00?style=for-the-badge">
</p>

<p align="center">
  <strong>Fork do AzaharPlus, feito pelo Poké Laranja, sem fins lucrativos.</strong><br>
  Identidade de uva, interface roxa e foco em jogar sem travadinhas em celulares modestos.
</p>

---


## O que é o Grape3DS?

O Grape3DS é um fork do **AzaharPlus** (que por sua vez é baseado no **Azahar** e no **Citra**), criado para rodar bem no **Samsung Galaxy A15s** (MediaTek Helio G99, Mali-G57, 4 GB de RAM) — e em aparelhos parecidos.

A ideia é simples: pegar uma base forte e já deixar tudo ajustado de fábrica, para você abrir o jogo e jogar, sem precisar caçar configuração escondida.

## 🍇 Online Grape (Tijolo 1 — v0.2)
Conta Grape própria + lobby de salas, criado do zero pelo Poké Laranja, sem depender de servidor da Nintendo: botão **🍇 Online** no app, criar conta (sem e-mail obrigatório, senha com hash forte), código de amigo Grape e sala SSB 3DS com heartbeat (some se o host cair). Backend leve em `server/grape-lobby/`, hospedável em free tier; modo local testa tudo no próprio aparelho. Partida online entre redes diferentes é o próximo tijolo — sem promessa furada.

## 🎮 Banco de cheats (v0.3)
Na tela de cheats de cada jogo (segurar o jogo → Cheats), botão **🍇 Buscar cheats**: o Grape3DS identifica o jogo pelo **Title ID**, busca os cheats no **Sharkive (FlagBrew)** — banco aberto da comunidade, GPL-3.0 — e coloca na lista, **desligados**; ligue um por vez no interruptor. Sem internet, usa o **cache offline** da última busca. Cheats são da comunidade: podem não funcionar em toda região/versão e podem travar o jogo ou estragar o save — faça backup do save antes.

## 📦 BoxArt — caixa do jogo (v0.3)
Segurando um jogo na lista, opção **🍇 Baixar BoxArt**: pelo mesmo **Title ID**, o Grape3DS baixa a **caixa do jogo** da internet (base aberta thor-3ds-db) e a lista passa a mostrar a caixa no lugar da capinha normal. Segurar o botão desliga e volta a capinha. Caixa baixada fica em cache offline; jogo sem caixa mantém a capinha normal.

## Recursos

- 🍇 **Identidade própria** — nome Grape3DS, ícone de uva minimalista, interface toda roxa e nome de usuário padrão do console: **Grape**.
- 🔐 **Jogos criptografados e CIA direto na pasta** — herdado do AzaharPlus: arquivos `.3ds`/`.cci` criptografados e `.cia` (jogos, atualizações e DLCs) podem ficar na pasta de jogos, sem precisar instalar um por um.
- 🖥️ **Tela cheia de verdade** — usa a área toda da tela, incluindo a região do notch/cutout, **sem esticar o jogo** (proporções originais das telas do 3DS preservadas) e **sem outlines/bordas decorativas** ao redor das telas. As sobras ficam em roxo escuro limpo.
- ⚡ **Preset Grape A15s anti-travadinha** — ajustes ligados por padrão para reduzir os engasgos de compilação de shaders:
  - compilação assíncrona de shaders ligada (desligável nas configurações);
  - cache de shaders em disco persistente;
  - resolução nativa 1x;
  - JIT ligado, CPU em 100% e limite de frames ligado.
- 💬 **Popup de créditos na primeira abertura** — aviso de que o fork é baseado no AzaharPlus, feito pelo Poké Laranja e sem fins lucrativos.
- 📦 **Pacote próprio** (`dev.grape3ds.emulator`) — instala ao lado do Azahar/AzaharPlus que você já tenha, sem substituir nada.

## Jogos na matriz de testes

Testes feitos no Samsung A15s. A v0.1 está em validação — relatos e logs são bem-vindos!

| Jogo | Situação |
|---|---|
| Pokémon Ultra Sun | Já rodava na base; alvo principal do preset anti-travadinha |
| Super Smash Bros. for Nintendo 3DS | Já rodava na base; alvo principal do preset anti-travadinha |
| The Legend of Zelda: Ocarina of Time 3D | Na matriz de testes da v0.1 |
| Super Mario 3D Land | Na matriz de testes da v0.1 |
| Animal Crossing: New Leaf — Welcome amiibo | Na matriz de testes da v0.1 |
| Hey! Pikmin | Na matriz de testes da v0.1 |
| Super Mario Maker for Nintendo 3DS | Na matriz de testes da v0.1 |

> Dica de teste: na primeira passagem por um trecho novo, alguns shaders ainda compilam. Na segunda passagem, com o cache quente, o jogo tende a ficar bem mais liso.

## Instalação (Android)

1. Baixe o APK do Grape3DS e instale no celular. O Android pode mostrar o aviso padrão de "app fora da loja" — isso é normal para APK instalado manualmente.
2. Abra o Grape3DS e confirme o popup de créditos.
3. Aponte a pasta onde estão os **seus** jogos (`.3ds`, `.cci` ou `.cia`) e jogue.
4. Se quiser comparar Vulkan e OpenGL, teste um de cada vez no mesmo trecho do jogo.

**Requisitos recomendados:** Android 10 ou mais novo, processador 64-bit (arm64) e 4 GB de RAM.


## Perguntas frequentes

**O Grape3DS substitui o Azahar/AzaharPlus que já tenho?**
Não. Ele usa pacote próprio (`dev.grape3ds.emulator`) e instala ao lado, sem apagar o outro emulador nem os dados dele.

**Preciso descriptografar meus jogos?**
Não. Como o AzaharPlus, o Grape3DS aceita arquivos criptografados e `.cia` direto na pasta de jogos. Você só precisa das suas próprias cópias.

**Por que deu uma travadinha na primeira vez que entrei numa área nova?**
Provavelmente um shader novo compilando. Com a compilação assíncrona e o cache em disco ligados, a segunda passagem pelo mesmo trecho tende a ser bem mais lisa.

**A tela cheia estica o jogo?**
Não. Ela usa a área toda da tela preservando a proporção original das telas do 3DS, sem outlines/bordas decorativas.

**O Grape3DS vem com jogos?**
Não. Nenhum jogo, chave, firmware ou arquivo de sistema é incluído. Use apenas cópias dos seus próprios jogos.

**É pago?**
Não. É um projeto de fã, gratuito e sem fins lucrativos, feito pelo Poké Laranja.

## Aviso importante

- ⚠️ **Nenhum jogo, chave, firmware ou arquivo de sistema é incluído** neste projeto. Use apenas cópias dos seus próprios jogos.
- O Grape3DS é um projeto de fã, **sem fins lucrativos** e sem nenhuma ligação com a Nintendo.
- Nintendo 3DS é marca da Nintendo. Este projeto não é afiliado nem endossado por ela.

## Créditos e licença

O Grape3DS é um fork do [AzaharPlus](https://github.com/AzaharPlus/AzaharPlus), baseado no [Azahar](https://github.com/azahar-emu/azahar) e no Citra. Todo o crédito pelo emulador vai para as equipes desses projetos e seus contribuidores.

- Feito pelo **Poké Laranja** 🍊🍇
- Licença: [GPL-3.0](LICENSE.txt) — o código-fonte completo está neste repositório.
