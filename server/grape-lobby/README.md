# Grape Lobby (Tijolo 1)
Backend leve custo zero, só biblioteca padrão do Python. Conta Grape (senha com hash scrypt, nunca texto puro), código de amigo, token HMAC, salas com heartbeat (somem em 45s sem sinal).
Rodar local: `GRAPE_SECRET=troque-isto python3 grape_lobby.py` (porta 8765 ou $PORT).
Free tier que dorme: apontar o start command para esse arquivo e definir GRAPE_SECRET. Sem e-mail/dados pessoais obrigatórios.
Endpoints: GET /health, POST /register, POST /login, GET /rooms, POST /rooms, POST /rooms/{id}/heartbeat, POST /rooms/{id}/close.
