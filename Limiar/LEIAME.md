# LIMIAR — 0.1.0 (Forge 1.20.1)

**Estado:** código-fonte ainda não compilado nem testado em jogo (o ambiente onde foi escrito não acessa o repositório do Forge). Espere talvez alguns erros na primeira compilação.

## Compilar
- No PC: instale JDK 17 e Gradle 8.8, rode `gradle build` nesta pasta. O .jar sai em `build/libs/` (vá para `mods/`). Para testar direto: `gradle runClient`.
- Sem instalar nada: suba a pasta (incluindo `.github`) para um repositório no GitHub; a aba Actions compila e o .jar aparece em Releases.

## Testar (cheats ligados)
`/tormento evento <nome>`: visitante (perto de uma porta), sono, vigia, imitador, andarilho, silencio, invasao, infestacao, transmissao (com o rádio no inventário), alucinacao.
`/tormento estado` mostra os três tormentos.

Sem comandos, nada acontece nos primeiros 5 minutos; o resto é liberado aos poucos.

## Criaturas
| | Visitante | Testemunha | Eco | Andarilho |
|-|-|-|-|-|
| Classe | Predador de soleira | Observador | Mimético | Colosso indiferente |
| Aparência | alto, braços longos, sorriso | haste de 3 pernas, um olho | quadrúpede com tentáculos | 30 blocos, cinco pernas |
| Mecânica | avança entre um olhar e outro | mantém a distância; só o alvo vê | grava e repete seus sons | pegadas e copas arrancadas |
| Inteligência | reage à porta e ao olhar | segue seu deslocamento | fica cauteloso a cada flagrante | não percebe você |
| Defesa | abrir a porta ou atacar | encarar por 8 s | olhar para ele; andar acompanhado | manter distância |
| Efeito | vigília | vigília | paranoia | pavor |

Origens: não são explicadas, de propósito.

## Sistema psicológico
Paranoia (imitações, falsas mensagens), Vigília (sussurros, respiração, rádio chama seu nome) e Pavor (lamentos sob o chão). Diminuem devagar, mais rápido ao ar livre de dia. Persistem após a morte.

## Configuração
`config/tormento-common.toml`: intensidade, intervalo, pegadas, infestação, mensagens falsas, portas. Pegadas também respeitam `mobGriefing`. **Teste em um mundo descartável:** pegadas, marcas e infestação alteram blocos.

## Limites atuais / próximas fases
Ainda não existem: cidade vazia, olho no céu, entidade subterrânea, fotografias/gravações, ninhos com ecossistema, LOD, esqueletos com juntas (a animação é por parte). A distância de criaturas é limitada pela distância de simulação/renderização. A memória de sons do Eco zera ao sair.

## Modelos
Malhas geradas por `tools/gerar_assets.py` (também texturas e sons). Edite e rode de novo.
