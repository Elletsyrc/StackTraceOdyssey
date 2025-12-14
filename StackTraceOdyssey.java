import java.util.ArrayList;
import java.util.Scanner;
import java.util.Random;
import java.util.HashMap;
import java.util.Map;

/**
 * STACK TRACE ODYSSEY
 * A Survival Horror / Dating Sim for Developers.
 * * INSTRUCTIONS:
 * 1. Compile: javac StackTraceOdyssey.java
 * 2. Run: java StackTraceOdyssey
 */
public class StackTraceOdyssey {

    // ==========================================
    // GLOBAL SETTINGS & UTILS
    // ==========================================
    static Scanner scanner = new Scanner(System.in);
    static Random random = new Random();
    static boolean gameRunning = true;
    static String currentLocation = "CUBICLE";
    
    // ==========================================
    // PLAYER STATE
    // ==========================================
    static class Player {
        String name = "Dev";
        int health = 100;
        int maxHealth = 100;
        int sanity = 100;     // Dropping this causes hallucinations
        int codingSkill = 1;  // Used for combat/hacking
        int charisma = 1;     // Used for romance
        ArrayList<String> inventory = new ArrayList<>();
        
        // Narrative Flags
        boolean hasMetMonster = false;
        boolean isRomancingMonster = false;
        int monsterAffection = 0;
        boolean firewallDisabled = false;
        boolean hasRootAccess = false;
    }
    
    static Player player = new Player();

    // ==========================================
    // MAIN GAME LOOP
    // ==========================================
    public static void main(String[] args) {
        printTitleCard();
        setupCharacter();

        while (gameRunning) {
            checkSanityEffects();
            printHUD();

            switch (currentLocation) {
                case "CUBICLE": roomCubicle(); break;
                case "HALLWAY_DARK": roomHallway(); break;
                case "BREAK_ROOM": roomBreakRoom(); break;
                case "SERVER_FARM": roomServerFarm(); break;
                case "CEO_OFFICE": roomCeoOffice(); break;
                case "BASEMENT_LEGACY": roomLegacyBasement(); break;
                case "THE_VOID": roomTheVoid(); break;
                case "MONSTER_DATE": roomMonsterDate(); break;
                default: 
                    System.out.println("ERROR: Location Not Found. Teleporting to Cubicle...");
                    currentLocation = "CUBICLE";
            }
        }
        scanner.close();
    }

    // ==========================================
    // SCENE LOGIC (THE BRANCHES)
    // ==========================================

    public static void roomCubicle() {
        printSlow("\n--- YOUR CUBICLE ---");
        printSlow("The fluorescent lights hum with a headache-inducing frequency.");
        printSlow("Your IDE is open. Lines of red code bleed down the screen like rain.");
        
        if (!player.inventory.contains("ID Badge")) {
            printSlow("You see your [ID Badge] sitting on the desk next to a cold coffee.");
        }

        System.out.println("\nWhat do you do?");
        System.out.println("1. Inspect the code on the screen.");
        System.out.println("2. Loot the desk.");
        System.out.println("3. Leave into the Dark Hallway.");
        System.out.println("4. Sleep under the desk (Give Up).");

        int choice = getIntInput(4);

        if (choice == 1) {
            printSlow("You squint at the code. It's a recursive function calling 'summon_demon()'.");
            printSlow("You fix a missing semicolon. +5 Coding Skill.");
            player.codingSkill += 5;
            player.sanity -= 5;
        } 
        else if (choice == 2) {
            if (!player.inventory.contains("ID Badge")) {
                printSlow("You picked up [ID Badge] and a stale [Donut].");
                player.inventory.add("ID Badge");
                player.inventory.add("Donut");
            } else {
                printSlow("The desk is empty, save for sticky notes crying for help.");
            }
        } 
        else if (choice == 3) {
            currentLocation = "HALLWAY_DARK";
        } 
        else if (choice == 4) {
            triggerEnding(1); // Ending: The Burnout
        }
    }

    public static void roomHallway() {
        printSlow("\n--- THE DARK HALLWAY ---");
        printSlow("The hallway stretches infinitely. The floor texture is flickering.");
        printSlow("To the North: The Server Farm (Requires ID).");
        printSlow("To the East: The Break Room.");
        printSlow("To the West: The CEO's Office.");
        printSlow("Downstairs: The Legacy Basement (DANGER).");

        // Random Event
        if (random.nextInt(10) > 6 && !player.hasMetMonster) {
            encounterMonsterFirstTime();
            return;
        }

        System.out.println("\nWhere do you go?");
        System.out.println("1. Server Farm.");
        System.out.println("2. Break Room.");
        System.out.println("3. CEO's Office.");
        System.out.println("4. Legacy Basement.");
        System.out.println("5. Return to Cubicle.");

        int choice = getIntInput(5);

        switch (choice) {
            case 1:
                if (player.inventory.contains("ID Badge")) {
                    printSlow("You swipe your badge. The door groans open.");
                    currentLocation = "SERVER_FARM";
                } else {
                    printSlow("Access Denied. You need an ID Badge.");
                }
                break;
            case 2: currentLocation = "BREAK_ROOM"; break;
            case 3: currentLocation = "CEO_OFFICE"; break;
            case 4: currentLocation = "BASEMENT_LEGACY"; break;
            case 5: currentLocation = "CUBICLE"; break;
        }
    }

    public static void roomBreakRoom() {
        printSlow("\n--- THE BREAK ROOM ---");
        printSlow("The vending machine lights flicker. The coffee pot contains a black sludge.");
        printSlow("There is a [Energy Drink] in the vending machine.");

        System.out.println("\n1. Drink the Black Sludge Coffee (Heal Sanity, Hurt Health).");
        System.out.println("2. Smash Vending Machine for Energy Drink.");
        System.out.println("3. Talk to the shivering Intern in the corner.");
        System.out.println("4. Leave.");

        int choice = getIntInput(4);

        if (choice == 1) {
            printSlow("It tastes like motor oil and deadlines. You feel alert but sick.");
            player.sanity += 20;
            player.health -= 10;
        } else if (choice == 2) {
            printSlow("CRASH! You got the [Red Bull]. Coding Skill up!");
            player.inventory.add("Red Bull");
            player.codingSkill += 10;
        } else if (choice == 3) {
            printSlow("Intern: 'I tried to exit vim... I've been here for 40 years...'");
            printSlow("He hands you a [USB Drive]. 'Take the root key...'");
            player.inventory.add("USB Drive (Root)");
        } else {
            currentLocation = "HALLWAY_DARK";
        }
    }

    public static void roomServerFarm() {
        printSlow("\n--- THE SERVER FARM ---");
        printSlow("It's freezing here. Rows of servers blink in unison.");
        printSlow("In the center is the MAINFRAME.");
        
        if (player.hasRootAccess) {
            printSlow("The Mainframe is unlocked.");
        } else {
            printSlow("The Mainframe is locked. Requires Root Key.");
        }

        System.out.println("\n1. Hack the Mainframe.");
        System.out.println("2. Destroy the Servers physically.");
        System.out.println("3. Search for spare parts.");
        System.out.println("4. Leave.");

        int choice = getIntInput(4);

        if (choice == 1) {
            if (player.inventory.contains("USB Drive (Root)")) {
                printSlow("Access Granted. You are now Root.");
                player.hasRootAccess = true;
                printSlow("You found the escape command... but also a 'Delete Universe' command.");
                
                System.out.println("1. Run escape.exe");
                System.out.println("2. Run sudo rm -rf / (Delete Everything)");
                int subChoice = getIntInput(2);
                if (subChoice == 1) triggerEnding(2); // Escape
                if (subChoice == 2) triggerEnding(3); // Destruction
            } else {
                printSlow("Access Denied. You trigger the security bots!");
                combatSystem("Security Bot", 30, 5);
            }
        } else if (choice == 2) {
            triggerEnding(4); // Rage Quit ending
        } else if (choice == 3) {
            printSlow("You found a [Mechanical Keyboard]. +20 Combat Damage.");
            player.inventory.add("Mech Keyboard");
        } else {
            currentLocation = "HALLWAY_DARK";
        }
    }

    public static void roomLegacyBasement() {
        printSlow("\n--- LEGACY CODE BASEMENT ---");
        printSlow("The air is thick with dust and Cobol. Spiders made of spaghetti code hang from the ceiling.");
        
        System.out.println("\n1. Dive into the Spaghetti Code.");
        System.out.println("2. Run away screaming.");

        int choice = getIntInput(2);

        if (choice == 1) {
            printSlow("You encounter a WILD MEMORY LEAK!");
            combatSystem("Memory Leak", 50, 10);
            if (player.health > 0) {
                printSlow("Defeating the leak revealed a secret passage to the Void.");
                currentLocation = "THE_VOID";
            }
        } else {
            currentLocation = "HALLWAY_DARK";
        }
    }
    
    public static void roomCeoOffice() {
        printSlow("\n--- CEO'S OFFICE ---");
        printSlow("Luxurious leather chair. A window overlooking a burning city.");
        printSlow("The Null Entity is here, sitting in the CEO's chair.");
        
        if (player.monsterAffection > 10) {
            printSlow("The Entity looks at you with... affection? It blushes in binary.");
        } else {
            printSlow("The Entity screeches, vibrating with malice.");
        }

        System.out.println("\n1. Attack the Entity.");
        System.out.println("2. Flirt with the Entity.");
        System.out.println("3. Ask for a raise.");
        System.out.println("4. Run.");

        int choice = getIntInput(4);

        if (choice == 1) {
            combatSystem("The Null Entity", 200, 20);
            if (player.health > 0) triggerEnding(5); // God Slayer
        } else if (choice == 2) {
            if (player.charisma > 5 || player.inventory.contains("Donut")) {
                printSlow("You offer the Entity a compliment (and maybe a donut).");
                printSlow("Entity: 'SYSTEM.OUT.PRINTLN(\"I... LIKE... YOU...\");'");
                player.monsterAffection += 10;
                player.isRomancingMonster = true;
                
                System.out.println("Ask the monster on a date?");
                System.out.println("1. Yes");
                System.out.println("2. No, just keep it professional.");
                if (getIntInput(2) == 1) {
                    currentLocation = "MONSTER_DATE";
                }
            } else {
                printSlow("You try to flirt, but you stutter. The Entity strikes you!");
                player.health -= 20;
            }
        } else if (choice == 3) {
            printSlow("The Entity laughs. Your sanity crumbles.");
            player.sanity = 0; // Triggers sanity death check later
        } else {
            currentLocation = "HALLWAY_DARK";
        }
    }
    
    public static void roomMonsterDate() {
        printSlow("\n--- ROMANCE: DINNER AT THE END OF THE UNIVERSE ---");
        printSlow("The Entity has simulated a candlelit dinner using CSS.");
        printSlow("It asks: 'WHAT IS YOUR DESIRED RETURN TYPE?'");
        
        System.out.println("\n1. 'Void. I want nothing but you.' (Charisma)");
        System.out.println("2. 'Integer. I want to be the one for you.' (Logic)");
        System.out.println("3. 'String. Let me weave you a tale.' (Creativity)");
        
        int choice = getIntInput(3);
        
        if (choice == 1) player.monsterAffection += 20;
        if (choice == 2) player.monsterAffection += 10;
        if (choice == 3) player.monsterAffection += 5;
        
        if (player.monsterAffection >= 30) {
            triggerEnding(6); // Monster Marriage
        } else {
            printSlow("The date went okay, but the Entity has commitment issues.");
            currentLocation = "CEO_OFFICE";
        }
    }
    
    public static void roomTheVoid() {
        printSlow("\n--- THE VOID ---");
        printSlow("Nothing exists here. Only the raw bytecode of reality.");
        printSlow("You see the Developer Console.");
        
        System.out.println("\n1. Rewrite Reality.");
        System.out.println("2. Jump into the abyss.");
        
        int choice = getIntInput(2);
        if (choice == 1) triggerEnding(7); // Become the Dev
        if (choice == 2) triggerEnding(8); // Infinite Loop
    }

    // ==========================================
    // COMBAT & ENCOUNTERS
    // ==========================================

    public static void encounterMonsterFirstTime() {
        printSlow("\n!!! WARNING !!!");
        printSlow("The Null Entity manifests! A swirling vortex of pixelated darkness.");
        player.hasMetMonster = true;
        
        System.out.println("1. Run!");
        System.out.println("2. Throw coffee at it!");
        System.out.println("3. Say 'Hello World'.");
        
        int choice = getIntInput(3);
        if (choice == 1) {
            printSlow("You barely escape!");
        } else if (choice == 2) {
            printSlow("The coffee enrages it! It hits you for 20 damage.");
            player.health -= 20;
        } else {
            printSlow("The entity pauses... It seems intrigued by your politeness.");
            player.charisma += 5;
            player.monsterAffection += 5;
        }
    }

    public static void combatSystem(String enemyName, int enemyHealth, int enemyDamage) {
        printSlow("\n*** COMBAT STARTED: " + enemyName + " ***");
        
        while (enemyHealth > 0 && player.health > 0) {
            System.out.println("\nYour HP: " + player.health + " | Enemy HP: " + enemyHealth);
            System.out.println("1. Syntax Smash (Uses Coding Skill)");
            System.out.println("2. DDoS Attack (High Risk, High DMG)");
            System.out.println("3. Heal (Drink Red Bull)");
            
            int choice = getIntInput(3);
            int damageDealt = 0;
            
            // Player Turn
            if (choice == 1) {
                damageDealt = random.nextInt(10) + player.codingSkill;
                if (player.inventory.contains("Mech Keyboard")) damageDealt += 10;
                printSlow("You smash your keyboard! Dealt " + damageDealt + " damage.");
            } else if (choice == 2) {
                if (random.nextBoolean()) {
                    damageDealt = 50;
                    printSlow("CRITICAL HIT! DDoS Successful.");
                } else {
                    printSlow("Packet Loss! Attack failed.");
                }
            } else if (choice == 3) {
                if (player.inventory.contains("Red Bull")) {
                    player.health += 30;
                    player.inventory.remove("Red Bull");
                    printSlow("You chug a Red Bull. HP Restored.");
                } else {
                    printSlow("You are out of drinks! You waste your turn crying.");
                }
            }
            
            enemyHealth -= damageDealt;
            
            // Enemy Turn
            if (enemyHealth > 0) {
                printSlow(enemyName + " attacks you!");
                player.health -= enemyDamage;
            }
        }
        
        if (player.health <= 0) {
            triggerEnding(9); // Death by Bug
        } else {
            printSlow("TARGET TERMINATED. You won!");
            player.codingSkill += 5;
        }
    }

    // ==========================================
    // ENDINGS
    // ==========================================
    
    public static void triggerEnding(int id) {
        printSlow("\n==========================================");
        switch (id) {
            case 1:
                System.out.println("ENDING 1/10: QUIET QUITTING");
                System.out.println("You went back to sleep under your desk.");
                System.out.println("Eventually, the pixels consumed you. You are now a comment in the code.");
                break;
            case 2:
                System.out.println("ENDING 2/10: HELLO WORLD (ESCAPE)");
                System.out.println("You ran the escape sequence.");
                System.out.println("You wake up in your bed. Your computer is off. It was a dream.");
                System.out.println("But why is there binary code written on your arm?");
                break;
            case 3:
                System.out.println("ENDING 3/10: DESTRUCTOR");
                System.out.println("You deleted the root directory.");
                System.out.println("The game crashes. The universe crashes.");
                System.out.println("You have won, but at what cost?");
                break;
            case 4:
                System.out.println("ENDING 4/10: HARDWARE ISSUE");
                System.out.println("You smashed the servers.");
                System.out.println("The simulation froze. You are trapped in a single frame forever.");
                break;
            case 5:
                System.out.println("ENDING 5/10: THE SENIOR DEVELOPER");
                System.out.println("You killed the Null Entity.");
                System.out.println("You take the CEO chair. You are the monster now.");
                System.out.println("Get back to work.");
                break;
            case 6:
                System.out.println("ENDING 6/10: MERGED BRANCHES (TRUE ROMANCE)");
                System.out.println("You and the Null Entity got married.");
                System.out.println("You live happily in a private repository.");
                System.out.println("Your children are beautiful little glitches.");
                break;
            case 7:
                System.out.println("ENDING 7/10: GOD MODE");
                System.out.println("You rewrote the reality.");
                System.out.println("You turned the horror game into a farming simulator.");
                System.out.println("Enjoy your corn.");
                break;
            case 8:
                System.out.println("ENDING 8/10: STACK OVERFLOW");
                System.out.println("You jumped into the void.");
                System.out.println("You fall forever. Recursion without a base case.");
                break;
            case 9:
                System.out.println("ENDING 9/10: RUNTIME ERROR (DEATH)");
                System.out.println("Your HP hit 0.");
                System.out.println("Garbage Collection has claimed you.");
                break;
            case 10: // Sanity Death
                System.out.println("ENDING 10/10: BLUE SCREEN OF DEATH");
                System.out.println("Your mind broke.");
                System.out.println("All you see is blue. All you hear is static.");
                break;
        }
        printSlow("==========================================");
        System.out.println("GAME OVER");
        System.exit(0);
    }

    // ==========================================
    // UTILITIES & SYSTEMS
    // ==========================================

    public static void checkSanityEffects() {
        if (player.sanity <= 0) {
            triggerEnding(10);
        } else if (player.sanity < 30) {
            System.out.println("WARNING: SANITY CRITICAL. TEXTURES FAILING.");
            // Occasionally print garbage text
            if (random.nextBoolean()) {
                System.out.println("Sys$#tem.Err^^or: Re@lity not fo&und.");
            }
        }
    }

    public static void printHUD() {
        System.out.println("\n------------------------------------------------");
        System.out.println("LOC: " + currentLocation + " | HP: " + player.health + " | SANITY: " + player.sanity);
        System.out.println("INV: " + player.inventory);
        System.out.println("------------------------------------------------");
    }

    public static void setupCharacter() {
        System.out.print("Enter your Username: ");
        player.name = scanner.nextLine();
        
        System.out.println("\nChoose your Class:");
        System.out.println("1. Backend Dev (High Coding, Low Charisma)");
        System.out.println("2. Frontend Dev (High Charisma, Low Health)");
        System.out.println("3. Full Stack (Balanced)");
        
        int choice = getIntInput(3);
        if (choice == 1) {
            player.codingSkill = 20; player.charisma = 1;
        } else if (choice == 2) {
            player.codingSkill = 5; player.charisma = 20; player.health = 80;
        } else {
            player.codingSkill = 10; player.charisma = 10;
        }
        
        printSlow("Welcome, " + player.name + ". Your shift begins now...");
    }

    public static int getIntInput(int max) {
        int input = -1;
        while (input < 1 || input > max) {
            System.out.print(">> ");
            if (scanner.hasNextInt()) {
                input = scanner.nextInt();
                if (input < 1 || input > max) System.out.println("Invalid selection.");
            } else {
                System.out.println("Please enter a number.");
                scanner.next();
            }
        }
        return input;
    }

    public static void printSlow(String text) {
        // Adds a slight delay for atmosphere, but speeds up if sanity is low
        int delay = (player.sanity < 50) ? 5 : 20; 
        
        for (char c : text.toCharArray()) {
            System.out.print(c);
            try { Thread.sleep(delay); } catch (Exception e) {}
        }
        System.out.println();
    }
    
    public static void printTitleCard() {
        System.out.println("#############################################");
        System.out.println("#                                           #");
        System.out.println("#        S T A C K   T R A C E              #");
        System.out.println("#             O D Y S S E Y                 #");
        System.out.println("#                                           #");
        System.out.println("#############################################");
        System.out.println("     Press Enter to Init(); ...              ");
        scanner.nextLine();
    }
}