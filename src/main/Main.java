/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package main;

import gui.LoginFrame;
import service.UserManager;

public class Main {
    public static void main(String[] args) {
        
        //Create UserManager object
        UserManager userManager = new UserManager();
        
        //Open LoginFrame
        new LoginFrame(userManager);
    }
}
