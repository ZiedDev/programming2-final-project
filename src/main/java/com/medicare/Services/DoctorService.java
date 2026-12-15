package com.medicare.Services;
import com.medicare.Exceptions.DataPersistenceException;
import com.medicare.Models.Scheduling.Department;
import com.medicare.Models.Scheduling.Doctor;
import com.medicare.Storage.DataStore;
import java.util.List;
import com.medicare.Models.Roles.Action;
import com.medicare.ui.core.Route;
import java.util.Collections;
// Owns: DataStore<Doctor>, DataStore<Department>
// Handles: doctor & department management, working schedules, consultation fees (PDF Sec 4.2)
public class DoctorService {
    private final DataStore<Doctor> doctorStore;
    private final DataStore<Department> departmentStore;
    private final List<Doctor> doctors;
    private final List<Department> departments;
    private final AuthService authService;
    public DoctorService(AuthService authService) throws DataPersistenceException { // appContext should pass authService to this service when initializing it
        this.doctorStore = new DataStore<>("doctors");
        this.departmentStore = new DataStore<>("departments");
        this.doctors = doctorStore.load();
        this.departments = departmentStore.load();
        this.authService = authService;
        if(departments.isEmpty()) {
            // Initialize with some default departments if none exist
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
    public List<Department> getDepartments() {
        authService.requireAuthorization(Route.DOCTORS, Action.READ);
        return Collections.unmodifiableList(departments);
    }
    public void addDepartment(Department department) throws DataPersistenceException {
        authService.requireAuthorization(Route.DOCTORS, Action.WRITE);
        departments.add(department);
        departmentStore.save(departments);
    }
    public void addDoctor(Doctor doctor) throws DataPersistenceException {
        authService.requireAuthorization(Route.DOCTORS, Action.WRITE);
        doctors.add(doctor);
        doctorStore.save(doctors);
    }
    
}
