package com.eventify.dao;
import java.util.List;

 import com.eventify.exception.DatabaseException;
 import com.eventify.model.User;
public interface UserDAO { User findByEmailAndPassword(String email,String password)throws DatabaseException;
     boolean emailExists(String email)throws DatabaseException;
     int save(User user)throws DatabaseException; List<User> findAll()throws DatabaseException; }
