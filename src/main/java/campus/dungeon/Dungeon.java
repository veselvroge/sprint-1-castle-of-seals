package campus.dungeon;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Scanner;

public final class Dungeon {
    private static final String[] MAP = {
        ".....",
        ".#...",
        ".....",
        "...#.",
        "....X"
    };
    private static final int TURN_LIMIT = 25;

    public static void main(String[] args) {
        try (Scanner input = new Scanner(System.in)) {
            Random random = new Random();
            System.out.println("=== ЗАМОК ДВУХ ПЕЧАТЕЙ ===");
            System.out.println("1 — новая игра, Q — выход");
            for (String command = read(input); !command.equals("q"); command = read(input)) {
                if (command.equals("1")) {
                    play(input, random);
                }
                System.out.println("1 — новая игра, Q — выход");
            }
        }
    }

    private static void play(Scanner input, Random random) {
        Hero hero = new Hero();
        List<Monster> monsters = new ArrayList<>();
        monsters.add(new Golem());
        monsters.add(new Fox());
        monsters.add(new Slime());
        System.out.println("Собери две печати и доберись до ворот X. Стены отмечены #.");
        System.out.println("W A S D + Enter — ход, E — снова вызвать монстра, Q — меню.");

        while (hero.health > 0 && hero.turns < TURN_LIMIT) {
            draw(hero, monsters);
            String command = read(input);
            if (command.equals("q")) {
                return;
            }
            if (!hero.move(command)) {
                System.out.println("Сюда нельзя пройти. Используй W, A, S, D или E.");
                continue;
            }

            for (Monster monster : monsters) {
                if (monster.at(hero.x, hero.y) && !monster.defeated) {
                    switch (monster.challenge(input, random)) {
                        case LEAVE:
                            return;
                        case WIN:
                            monster.defeated = true;
                            hero.seals++;
                            System.out.println("Печать получена!");
                            break;
                        case LOSE:
                            hero.health--;
                            System.out.println("Испытание провалено. Потеряна одна жизнь.");
                            break;
                    }
                }
            }

            if (MAP[hero.y].charAt(hero.x) == 'X') {
                if (hero.seals >= 2) {
                    System.out.println("Победа! Ворота открыты. Ходов: " + hero.turns);
                    return;
                }
                System.out.println("Ворота заперты. Для открытия нужны две печати.");
            }
        }
        System.out.println(hero.health == 0 ? "Жизни закончились." : "Время вышло. Ворота закрылись.");
    }

    private static void draw(Hero hero, List<Monster> monsters) {
        System.out.printf("%nЖизни: %d | Печати: %d/2 | Ходы: %d/%d%n",
            hero.health, hero.seals, hero.turns, TURN_LIMIT);
        char[][] cells = new char[MAP.length][];
        for (int y = 0; y < MAP.length; y++) {
            cells[y] = MAP[y].toCharArray();
        }
        for (Monster monster : monsters) {
            if (!monster.defeated) {
                cells[monster.y][monster.x] = monster.symbol;
            }
        }
        cells[hero.y][hero.x] = '@';
        for (char[] row : cells) {
            for (char cell : row) {
                System.out.print(cell + " ");
            }
            System.out.println();
        }
        System.out.println("@ герой   G голем   F лиса   S слизень   X ворота");
    }

    private static String read(Scanner input) {
        return input.hasNextLine() ? input.nextLine().strip().toLowerCase(Locale.ROOT) : "q";
    }

    private static final class Hero {
        private int x;
        private int y;
        private int health = 3;
        private int turns;
        private int seals;

        boolean move(String command) {
            int nextX = x;
            int nextY = y;
            switch (command) {
                case "w": case "ц": nextY--; break;
                case "s": case "ы": nextY++; break;
                case "a": case "ф": nextX--; break;
                case "d": case "в": nextX++; break;
                case "e": case "у": break;
                default: return false;
            }
            if (nextY < 0 || nextY >= MAP.length || nextX < 0 || nextX >= MAP[nextY].length()
                || MAP[nextY].charAt(nextX) == '#') {
                return false;
            }
            x = nextX;
            y = nextY;
            turns++;
            return true;
        }
    }

    private enum Result { WIN, LOSE, LEAVE }

    private abstract static class Monster {
        private final int x;
        private final int y;
        private final char symbol;
        private boolean defeated;

        Monster(int x, int y, char symbol) {
            this.x = x;
            this.y = y;
            this.symbol = symbol;
        }

        final boolean at(int x, int y) {
            return this.x == x && this.y == y;
        }

        abstract Result challenge(Scanner input, Random random);
    }

    private static final class Golem extends Monster {
        Golem() { super(2, 1, 'G'); }

        @Override
        Result challenge(Scanner input, Random random) {
            int start = 1 + random.nextInt(7);
            int step = 2 + random.nextInt(4);
            System.out.printf("Голем: подбери два кода. Продолжи ряд %d, %d, %d, ?%n",
                start, start + step, start + 2 * step);
            String first = read(input);
            if (first.equals("q")) {
                return Result.LEAVE;
            }
            if (!first.equals(Integer.toString(start + 3 * step))) {
                return Result.LOSE;
            }
            int left = 2 + random.nextInt(7);
            int right = 2 + random.nextInt(7);
            System.out.printf("Первый замок открыт. Второй код: %d × %d = ?%n", left, right);
            return answer(input, left * right);
        }
    }

    private static final class Fox extends Monster {
        Fox() { super(0, 3, 'F'); }

        @Override
        Result challenge(Scanner input, Random random) {
            int door = 1 + random.nextInt(3);
            System.out.println("Лиса: за одной дверью печать. Я оставила подсказку.");
            switch (door) {
                case 1: System.out.println("Она левее двери 2."); break;
                case 2: System.out.println("Она между дверями 1 и 3."); break;
                default: System.out.println("Она правее двери 2.");
            }
            System.out.println("Введи номер двери (1–3).");
            return answer(input, door);
        }
    }

    private static final class Slime extends Monster {
        Slime() { super(3, 2, 'S'); }

        @Override
        Result challenge(Scanner input, Random random) {
            int left = 2 + random.nextInt(8);
            int right = 2 + random.nextInt(8);
            System.out.printf("Слизень слился из %d и %d капель. Сколько капель всего?%n", left, right);
            return answer(input, left + right);
        }
    }

    private static Result answer(Scanner input, int expected) {
        String text = read(input);
        if (text.equals("q")) {
            return Result.LEAVE;
        }
        return text.equals(Integer.toString(expected)) ? Result.WIN : Result.LOSE;
    }
}
