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

    // Profile fields (A5), stored as fields 7-10 in users.txt.
    // Older 6-field lines still load: these default to empty.
    protected String phone = "";         // contact phone number
    protected String preferredArea = ""; // preferred collection area
    protected String aboutMe = "";       // short self description
    protected String profilePic = "";    // path or URL of the profile picture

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

    // Used by the admin's password reset (forgot password flow)
    public void setpassword(String password){
        this.password = password;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone == null ? "" : phone;
    }

    public String getPreferredArea() {
        return preferredArea;
    }

    public void setPreferredArea(String preferredArea) {
        this.preferredArea = preferredArea == null ? "" : preferredArea;
    }

    public String getAboutMe() {
        return aboutMe;
    }

    public void setAboutMe(String aboutMe) {
        this.aboutMe = aboutMe == null ? "" : aboutMe;
    }

    public String getProfilePic() {
        return profilePic;
    }

    public void setProfilePic(String profilePic) {
        this.profilePic = profilePic == null ? "" : profilePic;
    }

    // Update the whole profile at once (used by the profile edit screen).
    // Pipes are not allowed because they break the file format.
    public void updateProfile(String phone, String preferredArea,
                              String aboutMe, String profilePic) {
        setPhone(sanitize(phone));
        setPreferredArea(sanitize(preferredArea));
        setAboutMe(sanitize(aboutMe));
        setProfilePic(sanitize(profilePic));
    }

    private String sanitize(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("|", "/").replace("\n", " ").replace("\r", " ").trim();
    }

    // File format: userID|name|email|password|role|donorType|phone|area|about|pic
    public String toFileString() {
        String donorType = "-";
        if (this instanceof Donor) {
            donorType = ((Donor) this).getDonorType();
        }
        return userID + "|" + name + "|" + email + "|" + password + "|"
                + getRole() + "|" + donorType + "|"
                + phone + "|" + preferredArea + "|" + aboutMe + "|" + profilePic;
    }

    public abstract String getRole();

    public void displayUserInfo(){
        System.out.println("User ID:" + userID);
        System.out.println("Name:" + name);
        System.out.println("Email:" + email);
        System.out.println("Role:" + getRole());
    }
}

