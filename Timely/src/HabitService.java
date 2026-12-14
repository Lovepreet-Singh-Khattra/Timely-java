
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class HabitService {

    Scanner sc = new Scanner(System.in);

    public void addHabit(int userId) {

        System.out.print("Enter habit name: ");
        String name = sc.nextLine();

        String sql =
            "INSERT INTO habits(user_id, habit_name) VALUES(?,?)";

        Connection conn = DBConnection.getConnection();

        if (conn == null) {
            return;
        }

        try (Connection c = conn;
             PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setInt(1, userId);
            ps.setString(2, name);

            ps.executeUpdate();

            System.out.println("Habit added successfully!");

        } catch (SQLException e) {
            System.out.println(e.getMessage());
        }
    }

    public void viewHabits(int userId) {

        String sql = "SELECT * FROM habits WHERE user_id=?";

        Connection conn = DBConnection.getConnection();

        if (conn == null) {
            return;
        }

        try (Connection c = conn;
             PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setInt(1, userId);

            ResultSet rs = ps.executeQuery();

            System.out.println("\n----- YOUR HABITS -----");

            while (rs.next()) {

                int habitId = rs.getInt("id");

                System.out.println("ID: " + habitId);
                System.out.println("Habit: " + rs.getString("habit_name"));

                System.out.println(
                    "Last completed: " +
                    rs.getString("last_completed_date")
                );

                int[] streaks = calculateStreaks(c, habitId);

                System.out.println(
                    "Current streak: " + streaks[0] + " " +
                    getDayText(streaks[0])
                );

                System.out.println(
                    "Longest streak: " + streaks[1] + " " +
                    getDayText(streaks[1])
                );

                System.out.println("-----------------------");
            }

        } catch (SQLException e) {
            System.out.println(e.getMessage());
        }
    }

    public void markCompletedToday(int userId) {

        System.out.print("Enter habit ID: ");
        int id = Integer.parseInt(sc.nextLine());

        String sql =
            "INSERT IGNORE INTO habit_completions " +
            "(habit_id, completion_date) " +
            "SELECT id, ? FROM habits WHERE id=? AND user_id=?";

        Connection conn = DBConnection.getConnection();

        if (conn == null) {
            return;
        }

        try (Connection c = conn;
             PreparedStatement ps = c.prepareStatement(sql)) {

            LocalDate today = LocalDate.now();

            ps.setDate(1, java.sql.Date.valueOf(today));
            ps.setInt(2, id);
            ps.setInt(3, userId);

            int rows = ps.executeUpdate();

            if (rows > 0) {

                String updateSql =
                    "UPDATE habits SET last_completed_date=? " +
                    "WHERE id=? AND user_id=?";

                try (PreparedStatement updatePs =
                         c.prepareStatement(updateSql)) {

                    updatePs.setDate(1, java.sql.Date.valueOf(today));
                    updatePs.setInt(2, id);
                    updatePs.setInt(3, userId);

                    updatePs.executeUpdate();
                }

                System.out.println("Habit completed for today!");

                int[] streaks = calculateStreaks(c, id);

                System.out.println(
                    "Current streak: " + streaks[0] + " " +
                    getDayText(streaks[0])
                );

                System.out.println(
                    "Longest streak: " + streaks[1] + " " +
                    getDayText(streaks[1])
                );

            } else {

                String checkSql =
                    "SELECT id FROM habits WHERE id=? AND user_id=?";

                try (PreparedStatement checkPs =
                         c.prepareStatement(checkSql)) {

                    checkPs.setInt(1, id);
                    checkPs.setInt(2, userId);

                    ResultSet rs = checkPs.executeQuery();

                    if (rs.next()) {
                        System.out.println(
                            "Habit already completed today!"
                        );
                    } else {
                        System.out.println("Habit not found.");
                    }
                }
            }

        } catch (SQLException e) {
            System.out.println(e.getMessage());
        }
    }

    private int[] calculateStreaks(Connection c, int habitId)
            throws SQLException {

        List<LocalDate> dates = new ArrayList<>();

        String sql =
            "SELECT completion_date FROM habit_completions " +
            "WHERE habit_id=? ORDER BY completion_date ASC";

        try (PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setInt(1, habitId);

            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                dates.add(rs.getDate("completion_date").toLocalDate());
            }
        }

        if (dates.isEmpty()) {
            return new int[]{0, 0};
        }

        int longestStreak = 1;
        int currentRun = 1;

        for (int i = 1; i < dates.size(); i++) {

            if (ChronoUnit.DAYS.between(
                    dates.get(i - 1), dates.get(i)) == 1) {

                currentRun++;

            } else {
                currentRun = 1;
            }

            longestStreak = Math.max(longestStreak, currentRun);
        }

        int currentStreak = 0;

        LocalDate lastDate = dates.get(dates.size() - 1);
        LocalDate today = LocalDate.now();

        if (lastDate.equals(today) ||
            lastDate.equals(today.minusDays(1))) {

            currentStreak = 1;

            for (int i = dates.size() - 1; i > 0; i--) {

                if (ChronoUnit.DAYS.between(
                        dates.get(i - 1), dates.get(i)) == 1) {

                    currentStreak++;

                } else {
                    break;
                }
            }
        }

        return new int[]{currentStreak, longestStreak};
    }

    private String getDayText(int days) {
        return days == 1 ? "day" : "days";
    }

    public void showCompletedToday(int userId) {

        String sql =
            "SELECT COUNT(*) AS total FROM habits " +
            "WHERE user_id=? AND last_completed_date=?";

        Connection conn = DBConnection.getConnection();

        if (conn == null) {
            return;
        }

        try (Connection c = conn;
             PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setInt(1, userId);
            ps.setDate(2, java.sql.Date.valueOf(LocalDate.now()));

            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                System.out.println(
                    "Habits completed today: " + rs.getInt("total")
                );
            }

        } catch (SQLException e) {
            System.out.println(e.getMessage());
        }
    }
}
