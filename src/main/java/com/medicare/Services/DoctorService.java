package com.medicare.Services;

import com.medicare.Models.Roles.Action;
import com.medicare.Models.Scheduling.Department;
import com.medicare.Models.Scheduling.Doctor;
import com.medicare.Models.Scheduling.WorkingSchedule;
import com.medicare.Storage.DataStore;
import com.medicare.ui.core.Route;
import java.util.Collections;
import java.util.List;

public class DoctorService extends ObservableService {
    private final DataStore<Doctor> doctorStore;
    private final DataStore<Department> departmentStore;
    private final List<Doctor> doctors;
    private final List<Department> departments;
    private final AuthService authService;

    public DoctorService(AuthService authService) {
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

    public List<Department> getActiveDepartments() {
        authService.requireAuthorization(Route.DOCTORS, Action.READ);
        return Collections.unmodifiableList(departments.stream().filter(Department::isActive).toList());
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

    public void addDepartment(Department department) {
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
        departmentStore.save(departments);
        notifyObservers();
        ActivityLog.getInstance().record("Department added: " + name);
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

    public void deleteDepartment(String name) {
        authService.requireAuthorization(Route.DOCTORS, Action.DELETE);
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Department name cannot be blank");
        }
        String trimmed = name.trim();
        Department department = findDepartmentByName(trimmed);
        if (department == null) {
            throw new IllegalArgumentException("Department not found: " + trimmed);
        }
        boolean hasActiveDoctors = doctors.stream()
                .anyMatch(d -> d.isActive() && trimmed.equalsIgnoreCase(d.getDepartmentName()));
        if (hasActiveDoctors) {
            throw new IllegalStateException("Cannot deactivate department with active doctors");
        }
        department.setActive(false);
        departmentStore.save(departments);
        notifyObservers();
        ActivityLog.getInstance().record("Department deactivated: " + department.getName());
    }

    public void activateDepartment(String name) {
        authService.requireAuthorization(Route.DOCTORS, Action.UPDATE);
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Department name cannot be blank");
        }
        String trimmed = name.trim();
        Department department = findDepartmentByName(trimmed);
        if (department == null) {
            throw new IllegalArgumentException("Department not found: " + trimmed);
        }
        department.setActive(true);
        departmentStore.save(departments);
        notifyObservers();
        ActivityLog.getInstance().record("Department activated: " + department.getName());
    }

    public void addDoctor(Doctor doctor) {
        authService.requireAuthorization(Route.DOCTORS, Action.WRITE);
        if (doctor == null) {
            throw new IllegalArgumentException("Doctor cannot be null");
        }
        if (doctor.getDepartmentName() == null || doctor.getDepartmentName().isBlank()
                || findDepartmentByName(doctor.getDepartmentName()) == null) {
            throw new IllegalArgumentException("Doctor must have a valid department");
        }
        doctors.add(doctor);
        doctorStore.save(doctors);
        notifyObservers();
        ActivityLog.getInstance().record("Doctor added: " + doctor.getName());
    }

    public void updateDoctor(
            String doctorId,
            int consultationFee,
            WorkingSchedule workingSchedule,
            String departmentName,
            boolean active) {
        authService.requireAuthorization(Route.DOCTORS, Action.UPDATE);
        Doctor doctor = findById(doctorId);
        if (doctor == null) {
            throw new IllegalArgumentException("Doctor not found: " + doctorId);
        }
        if(departmentName == null || departmentName.isBlank() || findDepartmentByName(departmentName) == null) {
            throw new IllegalArgumentException("Doctor must have a department");
        }

        doctor.setConsultationFee(consultationFee);
        doctor.setWorkingSchedule(workingSchedule);
        doctor.setDepartmentName(departmentName.trim());
        doctor.setActive(active);
        doctorStore.save(doctors);
        notifyObservers();
    }

    public void linkUser(String doctorId, String userId) {
        authService.requireAuthorization(Route.DOCTORS, Action.UPDATE);
        Doctor doctor = findById(doctorId);
        if (doctor == null) {
            throw new IllegalArgumentException("Doctor not found: " + doctorId);
        }
        if (userId != null && !userId.isBlank()) {
            Doctor existing = findByUserId(userId);
            if (existing != null && !existing.getID().equals(doctor.getID())) {
                throw new IllegalStateException("This user is already linked to " + existing.getName());
            }
        }
        doctor.setUserID(userId == null || userId.isBlank() ? null : userId.trim());
        doctorStore.save(doctors);
        notifyObservers();
    }

    public void deleteDoctor(String doctorId) {
        authService.requireAuthorization(Route.DOCTORS, Action.DELETE);
        Doctor doctor = findById(doctorId);
        if (doctor == null) {
            throw new IllegalArgumentException("Doctor not found: " + doctorId);
        }
        doctor.setActive(false);
        doctorStore.save(doctors);
        notifyObservers();
        ActivityLog.getInstance().record("Doctor deactivated: " + doctor.getName());
    }

    public void activateDoctor(String doctorId) {
        authService.requireAuthorization(Route.DOCTORS, Action.UPDATE);
        Doctor doctor = findById(doctorId);
        if (doctor == null) {
            throw new IllegalArgumentException("Doctor not found: " + doctorId);
        }
        Department department = findDepartmentByName(doctor.getDepartmentName());
        if (department == null || !department.isActive()) {
            throw new IllegalStateException(
                    "Cannot activate doctor in an inactive department: " + doctor.getDepartmentName());
        }
        doctor.setActive(true);
        doctorStore.save(doctors);
        notifyObservers();
        ActivityLog.getInstance().record("Doctor activated: " + doctor.getName());
    }
}
