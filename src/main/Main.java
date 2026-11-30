/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package main;

import gui.LoginFrame;
import service.UserManager;
import service.FileManager;

public class Main {
    public static void main(String[] args) {
        
        //Create UserManager object
        UserManager userManager = new UserManager();
        
        FileManager.loadUsers(userManager);
        
        //Open LoginFrame
        new LoginFrame(userManager);
    }
}
