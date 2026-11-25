/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package model;

public class Donor extends User {
    private String donorType;
    
    public Donor(String userID, String name, 
                 String email, String password,
                 String donorType) {
        
        super(userID, name, email, password);

        this.donorType = donorType;
    }

    public String getDonorType() {
        return donorType;
    }

    public void setDonorType(String donorType) {
        this.donorType = donorType;
    }

    @Override
    public String getRole() {
        return "Donor";
    }

    // Display donor information
    @Override
    public void displayUserInfo() {

        super.displayUserInfo();

        System.out.println("Donor Type: " + donorType);
    }
}

    
    

