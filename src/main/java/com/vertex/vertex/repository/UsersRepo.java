package com.vertex.vertex.repository;

import com.vertex.vertex.entity.Users;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public interface UsersRepo extends JpaRepository<Users,String> {
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Transactional
    @Query("UPDATE Users u SET u.noOfReservedProjectsNames = COALESCE(u.noOfReservedProjectsNames, 0) + 1 WHERE u.email = :email")
    int incrementNameCount(@Param("email") String email);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Users u SET u.noOfReservedProjectsNames = u.noOfReservedProjectsNames - 1 WHERE u.email = :email AND u.noOfReservedProjectsNames > 0")
    int decrementNameCount(@Param("email") String email);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Transactional
    @Query("UPDATE Users u SET u.noOfProjectsLive = COALESCE(u.noOfProjectsLive, 0) + 1 WHERE u.email = :email")
    int incrementLiveProjectCount(@Param("email") String userEmail);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Transactional
    @Query("UPDATE Users u SET u.noOfProjectsLive = COALESCE(u.noOfProjectsLive, 0) - 1 WHERE u.email = :email")
    int decrementLiveProjectCount(@Param("email") String userEmail);
}
