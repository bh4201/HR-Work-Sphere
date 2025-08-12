package com.hr.service;

import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.hr.entity.LeaveTracker;
import com.hr.repository.LeaveTrackerRepo;

@Service
public class LeaveService {

    @Autowired
    private LeaveTrackerRepo leaveTrackerRepo;

    public LeaveTracker getOrCreateLeaveTracker(Integer employeeId) {
        Optional<LeaveTracker> existingTracker = leaveTrackerRepo.findByEmployeeId(employeeId);
        
        if (existingTracker.isPresent()) {
            return existingTracker.get();
        } else {
            // Create new leave tracker for employee with 40 leaves
            LeaveTracker newTracker = new LeaveTracker();
            newTracker.setEmployeeId(employeeId);
            newTracker.setTotalLeaves(40);
            newTracker.setUsedLeaves(0);
            return leaveTrackerRepo.save(newTracker);
        }
    }

    public void deductLeaves(Integer employeeId, Integer leaveDays) {
        LeaveTracker tracker = getOrCreateLeaveTracker(employeeId);
        
        if (tracker.getAvailableLeaves() >= leaveDays) {
            tracker.setUsedLeaves(tracker.getUsedLeaves() + leaveDays);
            leaveTrackerRepo.save(tracker);
        } else {
            throw new RuntimeException("Insufficient leave balance. Available: " + tracker.getAvailableLeaves() + ", Requested: " + leaveDays);
        }
    }

    public LeaveTracker getLeaveBalance(Integer employeeId) {
        return getOrCreateLeaveTracker(employeeId);
    }

    public boolean hasEnoughLeaves(Integer employeeId, Integer leaveDays) {
        LeaveTracker tracker = getOrCreateLeaveTracker(employeeId);
        return tracker.getAvailableLeaves() >= leaveDays;
    }
}
