/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

package model;

public class Admin extends User {

    private String adminLevel;

    public Admin(String userID, String name, String email,
                 String password, String adminLevel) {

        super(userID, name, email, password);
        this.adminLevel = adminLevel;
    }

    public String getAdminLevel() {
        return adminLevel;
    }

    public void setAdminLevel(String adminLevel) {
        this.adminLevel = adminLevel;
    }

    @Override
    public String getRole() {
        return "Admin";
    }

    @Override
    public void displayUserInfo() {
        super.displayUserInfo();
        System.out.println("Admin Level: " + adminLevel);
    }
}
