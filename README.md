# Siamese Twins (Сиамские близнецы)

A Fabric mod for **Minecraft 26.1.2** that links two players together.
Every few minutes the link changes: a rubber band, a living cannonball, a voodoo doll, a remote control for your friend, an angry sapling, and more.
One of you is the **Punisher**, the other is the **Victim** — and the roles swap.
The mod is fully bilingual: every chat message, title and HUD line is sent in each player's own language (Russian or English).

Два игрока связаны друг с другом. Каждые 5 минут связь меняется: резинка, живой снаряд, кукла Вуду, пульт от друга, злой саженец и ещё 14 связей.
Один — **Мучитель**, другой — **Жертва**, роли меняются.
Мод полностью двуязычный: все сообщения в чате, титры и HUD приходят каждому игроку на его языке (русский или английский).

## Requirements / Требования

| | |
|---|---|
| Minecraft | 26.1.2 |
| Fabric Loader | 0.20.1+ |
| Fabric API | 0.147.0+26.1.2 |
| Java | 25 |

## Install / Установка

1. Install [Fabric Loader](https://fabricmc.net/use/) for Minecraft 26.1.2.
2. Put [Fabric API](https://modrinth.com/mod/fabric-api) into your `mods` folder.
3. Put `siam-1.2.0.jar` into `mods`.
4. Launch the game. The mod works on a server too — only the server needs it, but installing it on clients is fine.

## Links / Связи

| Link | Связь |
|---|---|
| Rubber Band | Резинка |
| Living Cannonball | Живой снаряд |
| Magnets | Магниты |
| Hot Potato | Горячая картошка |
| Someone Else's Eyes | Чужие глаза |
| Immortal Fool | Бессмертный дурак |
| Friend Remote | Пульт от друга |
| Voodoo Doll | Кукла Вуду |
| Catapult | Катапульта |
| Home Run | Хоум-ран |
| Balloon | Воздушный шарик |
| Shadow | Тень |
| Shapeshift | Перевоплощение |
| Giant and Mite | Великан и кроха |
| Angry Sapling | Злой саженец |
| Forbidden | Запрещено |
| Your Face | Твоё лицо |
| Pocket Friend | Карманный друг |
| Leash | Поводок |
| Anvil | Наковальня |
| Antigravity | Антигравитация |

There are also **always-on rules** that work on top of every link: flint and steel, water bucket, milk, armor, shears, the upgrader, leaves, killing animals and feeding animals.

Поверх каждой связи всегда работают общие правила: огниво, ведро воды, молоко, броня, ножницы, апгрейдер, листва, убийство и кормление животных.

## Commands / Команды

All commands require permission level 2 (gamemaster).

| Command | Description |
|---|---|
| `/siam` | Current link and timer |
| `/siam next` | Start the next link |
| `/siam link <id>` | Start a specific link |
| `/siam swap` | Swap Punisher and Victim |
| `/siam pause` / `/siam resume` | Pause / resume the timer |
| `/siam stop` | Remove the current link |
| `/siam time <seconds>` | Set the time until the next link |
| `/siam list` | List all links |
| `/siam rules` | Show the rules |
| `/siam dummy` | Spawn an AI twin for single-player testing |
| `/siam act [what]` | Make the dummy act |

## Language / Язык

The language of every message is taken from the receiving client's game language:
`en*` gets English, everything else gets Russian.

Язык каждого сообщения берётся из языка игры получателя: `en*` — английский, всё остальное — русский.

## Build / Сборка

```bash
./gradlew build
```

The jar is written to `build/libs/siam-1.2.0.jar`.

## Author

**sodo206**

## License

All Rights Reserved.
