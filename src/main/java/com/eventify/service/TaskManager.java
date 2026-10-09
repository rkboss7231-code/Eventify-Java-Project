package com.eventify.service;
import java.util.*;
public class TaskManager {private final List<String> notifications=new ArrayList<>(); public synchronized void addNotification(String m){notifications.add(m);} public synchronized List<String> getNotifications(){return new ArrayList<>(notifications);}}
