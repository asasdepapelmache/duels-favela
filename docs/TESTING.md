# Roteiro de testes — Duels favela (Party Duels premium)

Este roteiro é para testar **no Paper 1.20.4** antes de colocar o jar em produção.
Os testes automáticos (`./gradlew build`) só cobrem a decisão de permissão e a revalidação de dono e de time.
Todo o resto (comandos, GUI, arena, inventário, teleporte) só se valida aqui.

Marque cada item com `[x]` e anote a versão do jar testado: `Duels-3.5.3-favela.__.jar`.

## O que mudou na favela.6 (reteste no mínimo isto)

A favela.5 passou neste roteiro inteiro. A favela.6 mudou três coisas:

1. **Um premium só.** Os níveis `duels.party.host.2v2/3v3/4v4/large` foram substituídos por uma única
   permissão, `duels.party.host`, que libera qualquer tamanho (2v2, 3v3, 4v4, desigual, até `party.max-size`).
   Ela já inclui `duels.party.create`. Seções **0** (grupos), **2**, **3** e **4**.
2. **Flecha ignora o fogo amigo.** Com o fogo amigo da party desligado, flecha (normal, com efeito ou espectral)
   acerta o colega de party e o próprio atirador. Soco, espada etc. continuam bloqueados. Tridente também continua bloqueado.
   Itens **1.10** e **10.2**.
3. **1v1 não depende de party.** O duelo só é de party quando **os dois** jogadores estão em party.
   Se só um está, `/duel` é um 1v1 normal (antes dava "não está em party"). A fila também passa a parear
   jogador em party como 1v1. Itens **8.6**, **8.8**, **8.9** e **8.10**.

---

## 0. Preparação

### Antes de tudo (rollback)
- [ ] Faça backup da pasta `plugins/Duels/` e do jar do Duels que está rodando hoje. Para voltar atrás: pare o
      servidor, restaure os dois e inicie de novo.
- [ ] Confira o SHA-256 do jar recebido (`sha256sum Duels-3.5.3-favela.6.jar` no Linux, ou
      `Get-FileHash Duels-3.5.3-favela.6.jar` no PowerShell) com o valor informado junto do jar.

### Servidor
- [ ] Servidor de teste **separado da produção**: Paper 1.20.4, Java 21, LuckPerms, Vault + um plugin de economia (opcional, só para o teste 7.3).
- [ ] Copie `out/Duels-<versão>.jar` para `plugins/` e inicie o servidor.
- [ ] O console mostra `Duels` habilitado sem erros. Anote qualquer stack trace.
- [ ] Se for atualizar um `plugins/Duels/` antigo (anterior à favela.5): um backup do `lang.yml` antigo foi criado e o novo contém
      `DUEL.party-start-failure.host-no-permission` (o `lang.yml` passou da versão 12 para a 13).

### Contas
São necessários até **9 jogadores** (4v4 + 1 extra para as trocas). Para o teste de 5v5, 10 ou mais.
Chamamos de **H** o host premium, **O** o dono da party adversária, e de **M1, M2…** os membros.

> **Não use contas OP para testar permissões.** Todas as permissões premium têm `default: op`, então um OP
> passa em tudo. Use `/deop <nome>` em todos os jogadores de teste.

### Permissões (LuckPerms)
Se o servidor de teste ainda tem os grupos da favela.5 (`premium2`, `premium3`, `premium4`, `premiumlarge`),
apague-os antes: `/lp deletegroup premium2` (e os outros três).
```
/lp group default permission unset duels.party
/lp group default permission unset duels.party.create
/lp creategroup premium
/lp group premium permission set duels.party.host true
/lp group premium permission set duels.party.create true
```
`duels.party.create` já vem junto com `duels.party.host`. A segunda linha só garante isso caso o LuckPerms
esteja configurado para não aplicar as permissões filhas do `plugin.yml`.
Para dar o premium: `/lp user <nome> parent add premium`. Para tirar: `/lp user <nome> parent remove premium`.
Para conferir: `/lp user <nome> permission check duels.party.host`.

### Arena, kit e fila
Como admin (pode ser OP):
```
/duels create teste          (arena)
/duels set teste 1           (em pé no ponto 1)
/duels set teste 2           (em pé no ponto 2)
/duels savekit teste         (com um inventário de teste)
/duels createqueue 0 teste   (fila 1v1 sem aposta, com o kit "teste")
```
- [ ] A arena `teste` aparece livre em `/duels list`.

**Antes de cada teste de "partida negada":** dê a cada jogador um item marcante (por exemplo 1 diamante
renomeado) e anote a posição de todos, para conferir que nada mudou.

---

## 1. Permissões de party

| # | Passo | Esperado | OK |
|---|---|---|---|
| 1.1 | Jogador **sem premium** digita `/party M1` | Mensagem de sem permissão citando `duels.party.create`. Nenhuma party é criada. | [ ] |
| 1.2 | **H** (premium) digita `/party M1` | Convite enviado. | [ ] |
| 1.3 | **M1** (sem premium, grupo default) digita `/party accept H` | M1 entra na party. | [ ] |
| 1.4 | M1 usa `/party list`, `/party toggle` (2x) e `/party leave` | Todos funcionam. | [ ] |
| 1.5 | M1 (membro, não dono) tenta `/party kick H` ou `/party transfer H` | Erro "não é o dono". | [ ] |
| 1.6 | Membro **não dono** digita `/duel O` (O também em party) | Erro "não é o dono" (`ERROR.party.is-not-owner`). Nenhum pedido é enviado. | [ ] |
| 1.7 | H faz `/party transfer M1` (M1 sem premium). M1 tenta `/party X` | M1 é o dono, mas recebe "sem permissão" (`duels.party.create`) e não convida ninguém. | [ ] |
| 1.8 | M1 (dono sem premium, do 1.7) usa `/party kick`, `/party friendlyfire` e `/party disband` | Funcionam (são ações de dono, não premium). | [ ] |
| 1.9 | Dono usa `/party friendlyfire` duas vezes | Liga e desliga o fogo amigo, com mensagem para a party. | [ ] |
| 1.10 | Fora de duelo, fogo amigo **desligado**: H atira uma flecha em M1, e atira para cima para acertar a si mesmo | As duas flechas causam dano. Um soco ou espadada em M1 continua bloqueado, com a mensagem de fogo amigo. | [ ] |

---

## 2. Qualquer tamanho funciona para quem é premium

Monte as duas parties com todos os membros online. Só H e O têm o premium, e **O** não precisaria dele para aceitar.

| # | Host | Partida | Esperado | OK |
|---|---|---|---|---|
| 2.1 | H premium | 2v2 | Partida começa. Todos são teleportados para a arena e recebem o kit. | [ ] |
| 2.2 | H premium | 3v3 | Partida começa. | [ ] |
| 2.3 | H premium | 4v4 | Partida começa. | [ ] |
| 2.4 | H premium | 5v5 (se houver contas) | Partida começa. | [ ] |
| 2.5 | Os dois em party de 1 (só o dono), **sem** premium | 1v1 entre parties de 1 | Partida começa sem exigir permissão. | [ ] |
| 2.6 | H premium envia 2v2. **O** é dono de party mas **não** tem `duels.party.host` (por exemplo, recebeu a party por `/party transfer`) e aceita | Partida começa: quem aceita não precisa de premium. | [ ] |
| 2.7 | Com `party.same-size-only: false` (+ `/duels reload`): H premium envia 3v2 (H com 3) | Partida 3v2 começa. Volte `same-size-only` para `true` depois. | [ ] |

---

## 3. Todos os pontos de entrada

Repita com **H premium em 2v2** (deve começar) e com **H sem premium em 2v2** (deve ser negado), para cada linha.
Para ter um H dono de party sem premium: H premium cria a party e depois `/lp user H parent remove premium`.

| # | Envio do pedido | Aceite | Premium começa | Sem premium negado | OK |
|---|---|---|---|---|---|
| 3.1 | `/duel O` → GUI → Enviar | `/duel accept H` | [ ] | [ ] | [ ] |
| 3.2 | `/1v1 O` → GUI → Enviar | clique em **[ACCEPT]** no chat | [ ] | [ ] | [ ] |
| 3.3 | `/duels:duel O` → GUI → Enviar | `/duels:duel accept H` | [ ] | [ ] | [ ] |
| 3.4 | `/duel O` → seletor de kit (se `own-inventory` estiver desligado) → Enviar | `/1v1 accept H` | [ ] | [ ] | [ ] |
| 3.5 | `/duel O 100 true teste` (argumentos extras, os dois em party) | — | Erro "opção indisponível para party". Nenhum pedido. | — | [ ] |

---

## 4. Host sem premium é negado

| # | Situação | Esperado | OK |
|---|---|---|---|
| 4.1 | H dono de party **sem** `duels.party.host`, 2v2 | H recebe `host-no-permission` com `duels.party.host` e `2v2`. Os outros recebem `host-not-allowed`. Nada acontece (ver seção 6). | [ ] |
| 4.2 | Mesmo H sem premium, 3v3 e 4v4 | Negado do mesmo jeito, com `3v3` / `4v4` na mensagem. | [ ] |
| 4.3 | H premium envia 2v2 e perde o premium entre o pedido e o aceite (`/lp user H parent remove premium`) | Negado no aceite. | [ ] |
| 4.4 | Um jogador que só tem uma permissão antiga (`/lp user X permission set duels.party.host.4v4 true`) e é dono de party tenta hospedar 2v2 | Negado: as permissões antigas de nível não valem mais. | [ ] |
| 4.5 | Após `/party transfer M1` (M1 sem premium), M1 envia um **novo** 2v2 e O aceita | Negado: M1 recebe `host-no-permission`. Transferir a party não transfere o premium. | [ ] |
| 4.6 | Customize `DUEL.party-start-failure.host-no-permission` no `lang.yml`, `/duels reload`, repita o 4.1 | Aparece o texto novo. Com o valor `''`, nenhuma mensagem aparece (e a partida continua negada). | [ ] |

---

## 5. Troca de time ou de dono entre o pedido e o início

Em todos: H (premium) envia um 2v2 para O, a mudança é feita **antes** de O aceitar, e então O aceita.

| # | Mudança antes do aceite | Esperado | OK |
|---|---|---|---|
| 5.1 | H faz `/party transfer M1` | Negado: `owner-changed`. | [ ] |
| 5.2 | O faz `/party transfer` para um membro, e **O** (ex-dono) tenta `/duel accept H` | Negado (O não é mais dono). | [ ] |
| 5.3 | O transfere para o membro **N**, e N tenta `/duel accept H` | Negado (o pedido não é dele). Precisa de um novo pedido. | [ ] |
| 5.4 | Um terceiro entra na party de H (fica 3v2) | Negado: "tamanhos diferentes" no aceite (com `same-size-only: true`) ou `team-changed`. | [ ] |
| 5.5 | Um membro sai da party de O (`/party leave`) | Negado: `team-changed` (ou "membros offline / tamanho diferente"). | [ ] |
| 5.6 | H expulsa M1 (`/party kick M1`) e convida outro jogador X (tamanho igual) | Negado: `team-changed`. | [ ] |
| 5.7 | M1 desloga | Negado (membros precisam estar online). | [ ] |
| 5.8 | H desfaz a party (`/party disband`) | Negado com `party-changed`. **Não** vira um 1v1. | [ ] |
| 5.9 | Sem mudança nenhuma (controle) | Partida começa. | [ ] |
| 5.10 | Depois de cada negação, H envia um **novo** pedido com o time atual | Partida começa. | [ ] |
| 5.11 | Com `party.same-size-only: false` no `config.yml` (+ `/duels reload`): H envia 2v2, um terceiro entra na party de H, e O aceita | Negado: `team-changed`. | [ ] |

---

## 6. Partida negada sem efeito colateral

Use os casos 4.1, 5.4 e 5.8. Para cada um, confira **todos** os itens:

| # | Conferir | OK |
|---|---|---|
| 6.1 | Ninguém foi teleportado (todos na mesma posição anotada). | [ ] |
| 6.2 | Inventários intactos (o item marcante continua lá, e ninguém recebeu kit). | [ ] |
| 6.3 | A arena continua livre em `/duels list` e na GUI de arenas. Logo depois, outro duelo usa a mesma arena normalmente. | [ ] |
| 6.4 | Nenhuma contagem e nenhum título de início na tela. | [ ] |
| 6.5 | Saldo (`/bal`) igual ao de antes. | [ ] |
| 6.6 | Ninguém ficou travado em "em partida": `/duel` para outra pessoa funciona e nenhum comando é bloqueado. | [ ] |
| 6.7 | Console sem erros. | [ ] |

---

## 7. Sem apostas em partida de party

| # | Passo | Esperado | OK |
|---|---|---|---|
| 7.1 | Na GUI de pedido de party, clicar em "Item Betting" | Erro "indisponível para party". | [ ] |
| 7.2 | H faz um **1v1** com aposta de itens ligada (sem party), termina, depois cria party e faz `/duel O` (O em party) → Enviar → O aceita | **Não** abre a tela de apostas. A partida de party começa normalmente, sem aposta. | [ ] |
| 7.3 | `/duel O 100` com os dois em party | Erro "indisponível para party". | [ ] |

---

## 8. 1v1 e filas

Itens 8.1 a 8.5 e 8.7: sem party nenhuma, com jogadores do grupo default.

| # | Passo | Esperado | OK |
|---|---|---|---|
| 8.1 | `/duel X` → GUI → Enviar → X `/duel accept` | 1v1 começa. Ninguém precisa de premium. | [ ] |
| 8.2 | `/duel X 100` (aposta em dinheiro) → X aceita | 1v1 com aposta. O dinheiro é descontado e pago ao vencedor como antes. | [ ] |
| 8.3 | 1v1 com aposta de itens (GUI) | A tela de apostas abre e funciona como antes. | [ ] |
| 8.4 | `/duel deny`, o pedido expira, `/duel toggle` | Comportamento original. | [ ] |
| 8.5 | Dois jogadores sem party: `/queue join` na fila `teste` (ou pela placa) | São pareados e o 1v1 começa. | [ ] |
| 8.6 | Jogador **em party** entra na fila e é pareado com alguém sem party (e depois com alguém também em party) | Nos dois casos começa um **1v1** normal, sem erro no console. A party não entra na arena. | [ ] |
| 8.7 | Fim de partida 1v1: vencedor, mensagens, estatísticas e espectador (`/spectate`) | Iguais ao original. | [ ] |
| 8.8 | H **em party** faz `/duel X` (X sem party) → Enviar → X aceita | 1v1 normal entre H e X. Os membros da party de H não entram. Aposta em dinheiro e de itens funcionam como num 1v1. | [ ] |
| 8.9 | X **sem party** faz `/duel H` (H em party) → H aceita | 1v1 normal. Também vale para um **membro** (não dono) de party. | [ ] |
| 8.10 | X (sem party) envia um 1v1 para H, depois X entra numa party, e H aceita | 1v1 normal (vale o que foi pedido). | [ ] |

---

## 9. Compatibilidade com o Paper 1.20.4 (port da Fase 1)

| # | Conferir | OK |
|---|---|---|
| 9.1 | GUIs com várias páginas (kits/arenas/filas com muitos itens): o título muda ao trocar de página, sem erro no console. | [ ] |
| 9.2 | Cabeças de jogador nas GUIs mostram a skin certa. | [ ] |
| 9.3 | Espectador: fica sem colisão durante a partida e volta ao normal ao sair. | [ ] |
| 9.4 | Itens de kit marcados como inquebráveis continuam inquebráveis. | [ ] |
| 9.5 | `/duels reload` sem erros. | [ ] |

---

## 10. A partida de party em si

Faça com um 2v2 que começou normalmente (H premium):

| # | Conferir | OK |
|---|---|---|
| 10.1 | Contagem de início aparece para os 4 jogadores. Durante a contagem ninguém se move ou ataca (se as opções do `config.yml` estiverem ligadas). | [ ] |
| 10.2 | Com fogo amigo **desligado**, soco/espada num colega não causa dano, mas **flecha causa** (no colega e no próprio atirador). Com fogo amigo **ligado** (`/party friendlyfire` antes da partida), tudo causa dano. | [ ] |
| 10.3 | Mensagens de morte aparecem quando alguém morre (`duel.send-death-messages: true`) e somem com `false` + `/duels reload`. | [ ] |
| 10.4 | Quando um time inteiro morre, o outro vence. Vencedor anunciado, todos voltam para onde estavam, com o inventário original. Um jogador que morre com a própria flecha conta como morto normalmente. | [ ] |
| 10.5 | Um jogador desloga no meio da partida: a partida continua para os outros e termina normalmente. Nenhum erro no console. | [ ] |
| 10.6 | Outro jogador usa `/spectate H` durante a partida: assiste e sai normalmente. | [ ] |
| 10.7 | Depois do fim, a arena volta a ficar livre e outro duelo (1v1 ou party) pode usá-la. | [ ] |
| 10.8 | As estatísticas e o ranking não dão nada exclusivo a quem é premium (nenhuma recompensa extra por hospedar). | [ ] |

---

## 11. Antes de colocar em produção

| # | Conferir | OK |
|---|---|---|
| 11.1 | Nenhum grupo comum tem `duels.party` (a permissão antiga dá `create` a todo mundo): `/lp group default permission info` e o mesmo nos outros grupos não premium. | [ ] |
| 11.2 | O grupo premium tem `duels.party.host` (e `duels.party.create`). Nenhum grupo comum tem `duels.party.host`. | [ ] |
| 11.3 | Nenhum grupo ainda usa as permissões antigas `duels.party.host.2v2/3v3/4v4/large` (elas não fazem mais nada). | [ ] |
| 11.4 | `/lp verbose on duels.party` enquanto alguém tenta hospedar mostra as checagens esperadas. Depois, `/lp verbose off`. | [ ] |
| 11.5 | O `lang.yml` de produção foi migrado (backup `lang-<data>.yml` criado) e as mensagens personalizadas antigas continuam lá. | [ ] |
| 11.6 | Pelo menos a seção "O que mudou na favela.6" foi testada nesta versão do jar, e as seções 1 a 10 na favela.5 ou na favela.6. | [ ] |

---

## Registro

| Data | Versão do jar | Quem testou | Resultado / problemas |
|---|---|---|---|
| | | | |
