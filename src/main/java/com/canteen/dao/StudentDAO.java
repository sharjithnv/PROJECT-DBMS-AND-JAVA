package com.canteen.dao;

import com.canteen.database.DBConnection;
import com.canteen.model.Student;
import com.canteen.util.PasswordUtil;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for Student operations.
 * Plain JDBC with PreparedStatement only.
 */
public class StudentDAO {

    public Student authenticate(String rollNoOrEmail, String plainPassword) throws SQLException {
        String sql = "SELECT student_id, roll_no, full_name, email, phone, password_hash, created_at " +
                "FROM students WHERE LOWER(roll_no) = LOWER(?) OR LOWER(email) = LOWER(?)";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, rollNoOrEmail.trim());
            ps.setString(2, rollNoOrEmail.trim());

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String storedHash = rs.getString("password_hash");
                    if (PasswordUtil.verifyPassword(plainPassword, storedHash)) {
                        return mapResultSetToStudent(rs);
                    }
                }
            }
        }
        return null;
    }

    public boolean register(Student student, String plainPassword) throws SQLException {
        String sql = "INSERT INTO students (roll_no, full_name, email, phone, password_hash) VALUES (?, ?, ?, ?, ?)";
        String hash = PasswordUtil.hashPassword(plainPassword);

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, student.getRollNo().trim().toUpperCase());
            ps.setString(2, student.getFullName().trim());
            ps.setString(3, student.getEmail().trim().toLowerCase());
            ps.setString(4, student.getPhone().trim());
            ps.setString(5, hash);

            int affected = ps.executeUpdate();
            if (affected > 0) {
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        student.setStudentId(keys.getInt(1));
                    }
                }
                student.setPasswordHash(hash);
                return true;
            }
        }
        return false;
    }

    public Student findById(int studentId) throws SQLException {
        String sql = "SELECT student_id, roll_no, full_name, email, phone, password_hash, created_at FROM students WHERE student_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, studentId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToStudent(rs);
                }
            }
        }
        return null;
    }

    public Student findByRollNo(String rollNo) throws SQLException {
        String sql = "SELECT student_id, roll_no, full_name, email, phone, password_hash, created_at FROM students WHERE LOWER(roll_no) = LOWER(?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, rollNo.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToStudent(rs);
                }
            }
        }
        return null;
    }

    public List<Student> findAll() throws SQLException {
        List<Student> list = new ArrayList<>();
        String sql = "SELECT student_id, roll_no, full_name, email, phone, password_hash, created_at FROM students ORDER BY roll_no ASC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapResultSetToStudent(rs));
            }
        }
        return list;
    }

    public boolean updateProfile(int studentId, String fullName, String phone) throws SQLException {
        String sql = "UPDATE students SET full_name = ?, phone = ? WHERE student_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, fullName.trim());
            ps.setString(2, phone.trim());
            ps.setInt(3, studentId);
            return ps.executeUpdate() > 0;
        }
    }

    private Student mapResultSetToStudent(ResultSet rs) throws SQLException {
        return new Student(
                rs.getInt("student_id"),
                rs.getString("roll_no"),
                rs.getString("full_name"),
                rs.getString("email"),
                rs.getString("phone"),
                rs.getString("password_hash"),
                rs.getTimestamp("created_at")
        );
    }
}

