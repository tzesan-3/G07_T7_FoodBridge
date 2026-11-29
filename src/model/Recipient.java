/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package model;

public class Recipient extends User {
    
    public Recipient( String userID, String name, 
                      String email, String password){
        
        super(userID, name, email, password);
    }
    
    @Override
    public String getRole(){
        return "Recipient";
    }
    
    @Override
    public void displayUserInfo(){
        super.displayUserInfo();
    }
}
