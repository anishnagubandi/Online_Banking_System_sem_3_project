package com.banking.OnlineBankingSystem.DAO;

import com.banking.OnlineBankingSystem.model.User;
import org.springframework.stereotype.Repository;

import java.sql.*;

@Repository
public class userDAO{

    private final databaseConnection dbConnecter = new databaseConnection();

    public int createUser(Connection conn, String username, String password, String role)throws SQLException {

        //query statement to create a new user
        String user="insert into User(username,password,role) values(?,?,?)";

        //to make sure that the user id is returned after creation for further usage,we use RETURN_GENERATED_KEYS.
        PreparedStatement ps=conn.prepareStatement(user, Statement.RETURN_GENERATED_KEYS);
        ps.setString(1,username);
        ps.setString(2,password);
        ps.setString(3,role);
        ps.executeUpdate();
        ResultSet rs = ps.getGeneratedKeys();//to get the user_id
        int user_id=-1;
        if(rs.next()){
            user_id=rs.getInt(1);
        }
        return user_id;//we return newly generated user_id.
    }

    public User findByUsername(String username) {
        String query = "SELECT userId, username, password, role FROM User WHERE username = ?";
        try (Connection conn = dbConnecter.createConnection()) {
            if (conn == null) {
                return null;
            }
            try (PreparedStatement ps = conn.prepareStatement(query)) {
                ps.setString(1, username);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        User user = new User(
                                rs.getString("username"),
                                rs.getString("password"),
                                rs.getString("role")
                        ) {};
                        user.setUserId(rs.getInt("userId"));
                        return user;
                    }
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    // Returns true if the given userId owns the specified customerId record in the Customer table.
    public boolean doesUserOwnCustomer(int userId, long customerId) {
        String query = "SELECT 1 FROM Customer WHERE customerId = ? AND userId = ?";
        try (Connection conn = dbConnecter.createConnection()) {
            if (conn == null) {
                return false;
            }
            try (PreparedStatement ps = conn.prepareStatement(query)) {
                ps.setLong(1, customerId);
                ps.setInt(2, userId);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next();
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }
}
