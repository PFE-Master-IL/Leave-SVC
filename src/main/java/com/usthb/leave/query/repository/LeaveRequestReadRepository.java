package com.usthb.leave.query.repository;

import com.usthb.leave.query.model.LeaveRequestView;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface LeaveRequestReadRepository extends CrudRepository<LeaveRequestView, String> {
    // findById(id) inherited — extend as needed for Redis-native queries
}
