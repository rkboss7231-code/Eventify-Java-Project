package com.eventify.model;
public class Organizer extends User { public Organizer(int id,String name,String email,String password){super(id,name,email,password,"organizer");} @Override public String getDashboardMessage(){return "Organizer Dashboard";} }
