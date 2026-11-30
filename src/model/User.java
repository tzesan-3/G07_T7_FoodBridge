/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package model;

public abstract class User {
    protected String userID;
    protected String name;
    protected String email;
    protected String password;
    
    public User(String userID,String name,
                String email,String password){
    
        this.userID = userID;
        this.name = name;
        this.email = email;
        this.password = password;
    }
    
    public String getUserID(){
        return userID;
    }
    
    public String getname(){
        return name;
    }
    
    public String getemail(){
        return email;
    }
    
    public String getpassword(){
        return password;
    }
    
    public abstract String getRole();
    
    public void displayUserInfo(){
        System.out.println("User ID:" + userID);
        System.out.println("Name:" + name);
        System.out.println("Email:" + email);
        System.out.println("Role:" + getRole());
    }
}

