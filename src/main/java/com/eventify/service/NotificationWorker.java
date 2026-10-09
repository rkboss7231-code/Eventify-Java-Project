package com.eventify.service;
public class NotificationWorker extends Thread {private final TaskManager manager;private final String message;public NotificationWorker(TaskManager manager,String message){this.manager=manager;this.message=message;}@Override public void run(){manager.addNotification(message);}}
