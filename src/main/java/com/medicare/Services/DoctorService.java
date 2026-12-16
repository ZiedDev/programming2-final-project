package com.medicare.Services;

import com.medicare.Exceptions.DataPersistenceException;
import com.medicare.Models.Roles.Action;
import com.medicare.Models.Scheduling.Department;
import com.medicare.Models.Scheduling.Doctor;
import com.medicare.Models.Scheduling.WorkingSchedule;
import com.medicare.Storage.DataStore;
import com.medicare.ui.core.Route;
import java.util.Collections;
import java.util.List;

// Owns: DataStore<Doctor>, DataStore<Department>
// Handles: doctor & department management, working schedules, consultation fees (PDF Sec 4.2)
public class DoctorService {
    private final DataStore<Doctor> doctorStore;
    private final DataStore<Department> departmentStore;
    private final List<Doctor> doctors;
    private final List<Department> departments;
    private final AuthService authService;

    public DoctorService(AuthService authService) throws DataPersistenceException {
        this.doctorStore = new DataStore<>("doctors");
        this.departmentStore = new DataStore<>("departments");
        this.doctors = doctorStore.load();
        this.departments = departmentStore.load();
        this.authService = authService;
        if (departments.isEmpty()) {
            departments.add(new Department("Cardiology"));
            departments.add(new Department("Neurology"));
            departments.add(new Department("Pediatrics"));
            departmentStore.save(departments);
        }
    }

    public List<Doctor> getDoctors() {
        authService.requireAuthorization(Route.DOCTORS, Action.READ);
        return Collections.unmodifiableList(doctors);
    }
    
    public List<Doctor> getActiveDoctors() {
        authService.requireAuthorization(Route.DOCTORS, Action.READ);
        return Collections.unmodifiableList(doctors.stream().filter(Doctor::isActive).toList());
    }

    public List<Department> getDepartments() {
        authService.requireAuthorization(Route.DOCTORS, Action.READ);
        return Collections.unmodifiableList(departments);
    }

    public Doctor findById(String id) {
        authService.requireAuthorization(Route.DOCTORS, Action.READ);
        if (id == null || id.isBlank()) {
            return null;
        }
        return doctors.stream()
                .filter(d -> id.equals(d.getID()))
                .findFirst()
                .orElse(null);
    }

    public Doctor findByUserId(String userId) {
        authService.requireAuthorization(Route.DOCTORS, Action.READ);
        if (userId == null || userId.isBlank()) {
            return null;
        }
        return doctors.stream()
                .filter(d -> userId.equals(d.getUserID()))
                .findFirst()
                .orElse(null);
    }

    public List<Doctor> getDoctorsByDepartment(String departmentName) {
        authService.requireAuthorization(Route.DOCTORS, Action.READ);
        if (departmentName == null || departmentName.isBlank()) {
            return List.of();
        }
        String trimmed = departmentName.trim();
        return doctors.stream()
                .filter(d -> trimmed.equalsIgnoreCase(d.getDepartmentName()))
                .toList();
    }

    public void addDepartment(Department department) throws DataPersistenceException {
        authService.requireAuthorization(Route.DOCTORS, Action.WRITE);
        if (department == null || department.getName() == null || department.getName().isBlank()) {
            throw new IllegalArgumentException("Department name cannot be blank");
        }
        String name = department.getName().trim();
        boolean exists = departments.stream().anyMatch(d -> d.getName().trim().equalsIgnoreCase(name));
        if (exists) {
            throw new IllegalArgumentException("Department already exists: " + name);
        }
        departments.add(new Department(name));
        try {
            departmentStore.save(departments);
        } catch (DataPersistenceException e) {
            departments.remove(departments.size() - 1);
            throw e;
        }
    }
    public Department findDepartmentByName(String name) {
        authService.requireAuthorization(Route.DOCTORS, Action.READ);
        if (name == null || name.isBlank()) {
            return null;
        }
        String trimmed = name.trim();
        return departments.stream()
                .filter(d -> trimmed.equalsIgnoreCase(d.getName()))
                .findFirst()
                .orElse(null);
    }

    public void deleteDepartment(String name) throws DataPersistenceException {
        authService.requireAuthorization(Route.DOCTORS, Action.DELETE);
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Department name cannot be blank");
        }
        String trimmed = name.trim();
        boolean inUse = doctors.stream().anyMatch(d -> trimmed.equalsIgnoreCase(d.getDepartmentName()));
        if (inUse) {
            throw new IllegalStateException("Cannot delete department with assigned doctors");
        }
        int idx = -1;
        for (int i = 0; i < departments.size(); i++) {
            if (departments.get(i).getName().equalsIgnoreCase(trimmed)) {
                idx = i;
                break;
            }
        }
        if (idx == -1) {
            throw new IllegalArgumentException("Department not found: " + trimmed);
        }
        Department removed = departments.remove(idx);
        try {
            departmentStore.save(departments);
        } catch (DataPersistenceException e) {
            departments.add(idx, removed);
            throw e;
        }
    }

    public void addDoctor(Doctor doctor) throws DataPersistenceException {
        authService.requireAuthorization(Route.DOCTORS, Action.WRITE);
        if (doctor == null) {
            throw new IllegalArgumentException("Doctor cannot be null");
        }
        if (doctor.getDepartmentName() == null || doctor.getDepartmentName().isBlank()
                || findDepartmentByName(doctor.getDepartmentName()) == null) {
            throw new IllegalArgumentException("Doctor must have a valid department");
        }
        doctors.add(doctor);
        try {
            doctorStore.save(doctors);
        } catch (DataPersistenceException e) {
            doctors.remove(doctors.size() - 1);
            throw e;
        }
    }

    public void updateDoctor(
            String doctorId,
            int consultationFee,
            WorkingSchedule workingSchedule,
            String departmentName,
            boolean active) throws DataPersistenceException {
        authService.requireAuthorization(Route.DOCTORS, Action.UPDATE);
        Doctor doctor = findById(doctorId);
        if (doctor == null) {
            throw new IllegalArgumentException("Doctor not found: " + doctorId);
        }
        if(departmentName == null || departmentName.isBlank() || findDepartmentByName(departmentName) == null) {
            throw new IllegalArgumentException("Doctor must have a department");
        }
        int prevFee = doctor.getConsultationFee();
        WorkingSchedule prevSchedule = doctor.getWorkingSchedule();
        String prevDept = doctor.getDepartmentName();
        boolean prevActive = doctor.isActive();

        doctor.setConsultationFee(consultationFee);
        doctor.setWorkingSchedule(workingSchedule);
        doctor.setDepartmentName(departmentName.trim());
        doctor.setActive(active);

        try {
            doctorStore.save(doctors);
        } catch (DataPersistenceException e) { //might do memento here 
            doctor.setConsultationFee(prevFee);
            doctor.setWorkingSchedule(prevSchedule);
            doctor.setDepartmentName(prevDept);
            doctor.setActive(prevActive);
            throw e;
        }
    }

    public void deleteDoctor(String doctorId) throws DataPersistenceException {
        authService.requireAuthorization(Route.DOCTORS, Action.DELETE);
        Doctor doctor = findById(doctorId);
        if (doctor == null) {
            throw new IllegalArgumentException("Doctor not found: " + doctorId);
        }
        boolean prevActive = doctor.isActive();
        doctor.setActive(false);
        try {
            doctorStore.save(doctors);
        } catch (DataPersistenceException e) {
            doctor.setActive(prevActive);
            throw e;
        }
    }
}
