
package com.frenziedsword;

import com.frenziedsword.dictionary.Dictionary;
import com.frenziedsword.game.GameEngine;
import com.frenziedsword.game.GameLobby;

import java.io.IOException;
import java.util.Scanner;

public class Main {

    public static void main(String[] args) throws IOException {
        Dictionary dictionary = new Dictionary();
        Scanner scanner = new Scanner(System.in);
        GameLobby lobby = new GameLobby(scanner, dictionary);

        System.out.println("==============================");
        System.out.println("          WORD CHAIN");
        System.out.println("==============================");

        System.out.println("/join         - Join the lobby");
        System.out.println("/joinbot      - Add virtual player");
        System.out.println("/players      - Show players");
        System.out.println("/startclassic - Classic mode");
        System.out.println("/starthard    - Hard mode");
        System.out.println("/startcfl     - CFL mode");
        System.out.println("/exit         - Exit");

        while (true) {
            System.out.print("\nCommand: ");
            String command = scanner.nextLine().trim();
            if (command.equalsIgnoreCase("/exit")) {
                System.out.println("Exiting Word Chain...");
                break;
            }
            lobby.handleCommand(command);
            GameEngine engine = lobby.getGameEngine();
            if (engine != null) {
                engine.play();
                break;
            }
        }
    }
}
