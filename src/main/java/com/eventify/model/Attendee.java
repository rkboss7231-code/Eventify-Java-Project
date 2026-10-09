package com.eventify.model;
public class Attendee extends User { public Attendee(int id,String name,String email,String password){super(id,name,email,password,"attendee");} @Override public String getDashboardMessage(){return "Attendee Dashboard";} }
