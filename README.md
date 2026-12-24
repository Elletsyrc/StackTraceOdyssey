
![Stack Trace Odyssey](docs/banners/banner-title.png)

**A survival horror / dating sim for developers, by Crystelle Villanueva**

🟣 Story 🔵 Gameplay 🟢 Code 🟠 License

It is 11 PM on a Friday. The deploy was pushed to dawn, the build is haunted and the doors are locked. You have 45 moves to get out, or to fix it.

![Title screen](docs/01-title.png)

![How to play](docs/banners/banner-play.png)

### 🚀 Run it
Needs JDK 8 or later and a terminal at least 80 x 28.

```bash
javac -d out src/StackTraceOdyssey.java
java -cp out StackTraceOdyssey          # add --plain for no color
```

### 🎮 Basics
Type a number and press Enter. Watch your ❤️ **HP**, 🧠 **sanity**, 🪙 **coins** and ⏳ **moves** at the bottom of each room. Your class sets your starting coding skill, charm and health.


![Screenshots](docs/banners/banner-shots.png)

No endings or late-game scenes are shown.

### 🟣 Getting started

**Choose a class**

![Choose a class](docs/02-class.png)

**Your cubicle**

![Your cubicle](docs/03-cubicle.png)

### 🔵 Places

**Dark hallway**

![Dark hallway](docs/04-hallway.png)

**Break room**

![Break room](docs/05-break-room.png)

**QA lab**

![QA lab](docs/06-qa-lab.png)

**Rooftop**

![Rooftop](docs/07-rooftop.png)

**Server farm**

![Server farm](docs/08-server-farm.png)

**Legacy basement**

![Legacy basement](docs/09-basement.png)

**CEO's office**

![CEO's office](docs/10-ceo-office.png)

### 🟢 Core features

**Conversations**

![Conversations](docs/11-dialogue.png)

**Bug hunt**

![Bug hunt](docs/12-bug-hunt.png)

**Dice skill check**

![Dice skill check](docs/13-skill-check.png)

**Vending shop**

![Vending shop](docs/14-shop.png)

**Combat**

![Combat](docs/15-combat.png)

### 🔴 Early cutscenes

**Blackout**

![Blackout](docs/16-blackout.png)

**Message flood**

![Message flood](docs/17-messages.png)

![Inside the code](docs/banners/banner-code.png)

Everything lives in one file, `src/StackTraceOdyssey.java`, using only the Java standard library. **The source itself contains spoilers.**

### 🟣 1. Waking up: `main`
The story starts in `main`. It turns on color, plays the title animation, asks your name and class, and tells you the premise. Then it enters the loop that is the whole night: take one `step`, spend one move, check whether an interlude is due, and check whether you are still standing. When an ending is set, the loop stops and `finale` plays.

### 🔵 2. Drawing the world: `Screen`, `Canvas`, `C`
`Canvas` is a grid of characters, each with its own color from `C`. Scenes write text and sprites onto it, and `Screen` frames the grid and redraws it in place. `Screen` also handles input, so every menu behaves the same way.

### 🔵 3. Making it move: `Painter`, `Art`, `Particles`
A `Painter` is a small recipe that draws one frame for a given moment `t`. `Art.play` calls it about 30 times a second, opens each animation with a circular wipe, and eases motion so it settles gently. `Particles` adds bursts, shockwaves and trails, and `Art.talk` types out dialogue.

### 🟢 4. Who you are: the state
A few static fields remember your health, sanity, skill, charm, coins and remaining moves. `inv` holds your items, while `done` and `talks` remember what has already happened, so the world can respond to it.

### 🟢 5. Where you go: `scene`, `menu`, `step`
`scene` paints each location. `menu` shows it with a line of story and your options, and `ask` counts every decision. `step` is the map: it looks at where you are, offers the choices and applies what follows.

### 🟢 6. People: `portrait`, `chat`
Conversations are stored as data: a line, three replies, the reply that lands, and two reactions. `chat` shows an animated portrait and remembers how far you have come with each character.

### 🟠 7. Trouble: `fight`, `bugHunt`, `roll`, `shop`
`fight` runs turn-based combat with six moves and health bars. `bugHunt` asks you to pick the right fix, with a bonus for speed. `roll` animates a 20-sided die plus your bonus. `shop` turns coins into items.

### 🔴 8. The night interrupts: `interlude`
After about every five choices, an animated scene breaks in with its own dialogue and a decision. Six of them take turns.

### 🔴 9. How it ends: `End`, `finale`
`End` lists 14 endings, each with a title, two closing lines, a color and an animation style. `finale` plays the matching cutscene. How to reach them is for you to find.

### 🧩 Adding your own
- **Conversation:** edit the `PIP`, `TESS` or `NULLY` lines.
- **Bug puzzle:** add a row to `BUGS`.
- **Room:** add a painter in `scene`, a case in `step`, and a door from another room.

![License](docs/banners/banner-license.png)

MIT License. Copyright (c) 2026 Crystelle Villanueva. See [LICENSE](LICENSE).
