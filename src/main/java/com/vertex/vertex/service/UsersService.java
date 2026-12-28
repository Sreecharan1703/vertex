package com.vertex.vertex.service;

import com.vertex.vertex.entity.Users;
import com.vertex.vertex.repository.UsersRepo;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class UsersService {
   private final UsersRepo usersRepo;
   UsersService(UsersRepo usersRepo) {
       this.usersRepo = usersRepo;
   }

   public boolean userExists(String email) {
       return usersRepo.existsById(email);
   }

   public boolean addUser(Users user) {
       try {
           usersRepo.save(user);
           return true;
       }
       catch (Exception e) {
           return false;
       }
   }

    public int countUsedNames(String email){
        Optional<Users> user =  usersRepo.findById(email);
        if(user.isPresent()){
            return user.get().getNoOfReservedProjectsNames();
        }
        else throw new RuntimeException("No Such User Exists");
    }

    public int getMaxNamesLimit(String email){
        Optional<Users> user =  usersRepo.findById(email);
        if(user.isPresent()){
            return user.get().getLimitOfProjectNames();
        }
        else throw new RuntimeException("No Such User Exists");
    }
}
