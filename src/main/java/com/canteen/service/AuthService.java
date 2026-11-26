package com.canteen.service;

import com.canteen.dao.AdminDAO;
import com.canteen.dao.StudentDAO;
import com.canteen.model.Admin;
import com.canteen.model.Student;

import java.sql.SQLException;

/**
 * Service orchestrating authentication for both Students and Admins.
 */
public class AuthService {

    private final StudentDAO studentDAO = new StudentDAO();
    private final AdminDAO adminDAO = new AdminDAO();

    public Student loginStudent(String rollNoOrEmail, String password) throws SQLException {
        if (rollNoOrEmail == null || rollNoOrEmail.trim().isEmpty() || password == null || password.isEmpty()) {
            return null;
        }
        return studentDAO.authenticate(rollNoOrEmail, password);
    }

    public boolean registerStudent(Student student, String password) throws SQLException {
        if (student == null || password == null || password.trim().isEmpty()) {
            return false;
        }
        return studentDAO.register(student, password);
    }

    public Admin loginAdmin(String username, String password) throws SQLException {
        if (username == null || username.trim().isEmpty() || password == null || password.isEmpty()) {
            return null;
        }
        return adminDAO.authenticate(username, password);
    }
}

