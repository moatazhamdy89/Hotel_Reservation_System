package com.hotel.manager;

import com.hotel.enums.ReservationStatus;
import com.hotel.model.Invoice;
import com.hotel.model.Reservation;
import com.hotel.model.Room;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import com.hotel.enums.RoomStatus;

public class DashboardManager {

    private LocalDate reportDate;

    private final ReservationManager reservationManager;
    private final InvoiceManager invoiceManager;
    private final RoomManager roomManager;

    public DashboardManager() {
        this(
                LocalDate.now(),
                new ReservationManager(),
                new InvoiceManager(),
                new RoomManager()
        );
    }

    public DashboardManager(
            LocalDate reportDate,
            ReservationManager reservationManager,
            InvoiceManager invoiceManager,
            RoomManager roomManager) {

        if (reportDate == null
                || reservationManager == null
                || invoiceManager == null
                || roomManager == null) {
            throw new IllegalArgumentException(
                    "Dashboard dependencies are required");
        }

        this.reportDate = reportDate;
        this.reservationManager = reservationManager;
        this.invoiceManager = invoiceManager;
        this.roomManager = roomManager;
    }

    public LocalDate getReportDate() {
        return reportDate;
    }

    public void setReportDate(LocalDate reportDate) {
        if (reportDate == null) {
            throw new IllegalArgumentException(
                    "Report date is required");
        }

        this.reportDate = reportDate;
    }

    // Scheduled check-ins on report date

    public long calculateCheckInsCount() {

        List<Reservation> reservations =
                reservationManager.findAllReservations();

        long count = 0;

        for (Reservation reservation : reservations) {

            ReservationStatus status = reservation.getStatus();

            if (status == ReservationStatus.PENDING
                    || status == ReservationStatus.CANCELLED) {
                continue;
            }

            if (reportDate.equals(reservation.getCheckInDate())) {
                count++;
            }
        }

        return count;
    }

    public int calculateRoomsCountByStatus(RoomStatus status) {

        int count = 0;

        for (Room room : roomManager.findAllRooms()) {

            if (room.getStatus() == status) {
                count++;
            }
        }

        return count;
    }

    // Scheduled check-outs on report date

    public long calculateCheckOutsCount() {

        List<Reservation> reservations =
                reservationManager.findAllReservations();

        long count = 0;

        for (Reservation reservation : reservations) {

            ReservationStatus status = reservation.getStatus();

            if (status == ReservationStatus.PENDING
                    || status == ReservationStatus.CANCELLED) {
                continue;
            }

            if (reportDate.equals(reservation.getCheckOutDate())) {
                count++;
            }
        }

        return count;
    }

    // Reservations created on report date

    public long calculateNewBookingsCount() {

        List<Reservation> reservations =
                reservationManager.findAllReservations();

        long count = 0;

        for (Reservation reservation : reservations) {
            if (reportDate.equals(reservation.getBookingDate())) {
                count++;
            }
        }

        return count;
    }

    public long calculateCancellationsCount() {

        List<Reservation> reservations =
                reservationManager.findAllReservations();

        long count = 0;

        for (Reservation reservation : reservations) {
            if (reservation.getStatus() == ReservationStatus.CANCELLED
                    && reportDate.equals(reservation.getCancellationDate())) {
                count++;
            }
        }

        return count;
    }

    // Count all reservations

    public int getTotalReservations() {
        return reservationManager.findAllReservations().size();
    }

    // Calculate total revenue

    public BigDecimal calculateTotalRevenue() {

        List<Invoice> invoices = invoiceManager.findAllInvoices();

        BigDecimal total = BigDecimal.ZERO;

        for (Invoice invoice : invoices) {
            if (invoice.isPaid()) {
                total = total.add(invoice.getTotalAmount());
            }
        }

        return total.setScale(2, RoundingMode.HALF_UP);
    }

    public long calculatePendingInvoicesCount() {

        long count = 0;

        List<Invoice> invoices =
                invoiceManager.findAllInvoices();

        for (Invoice invoice : invoices) {

            if (!invoice.isPaid()) {

                count++;
            }
        }

        return count;
    }

    public List<Reservation> getRecentReservations(int limit) {

        if (limit <= 0) {
            throw new IllegalArgumentException(
                    "Limit must be positive");
        }

        List<Reservation> reservations =
                getSortedReservations();

        List<Reservation> recentReservations =
                new ArrayList<>();

        for (int i = 0;
             i < reservations.size() && i < limit;
             i++) {

            recentReservations.add(reservations.get(i));
        }

        return recentReservations;
    }


    public long calculateReservationsCountByStatus(
            ReservationStatus status) {

        List<Reservation> reservations =
                reservationManager.findAllReservations();

        long count = 0;

        for (Reservation reservation : reservations) {

            if (reservation.getStatus() == status) {

                count++;
            }
        }

        return count;
    }


    public List<Reservation> getSortedReservations() {

        List<Reservation> reservations =
                new ArrayList<>(
                        reservationManager.findAllReservations()
                );

        for (int i = 0; i < reservations.size() - 1; i++) {

            for (int j = i + 1; j < reservations.size(); j++) {

                Reservation r1 = reservations.get(i);
                Reservation r2 = reservations.get(j);

                if (r2.getBookingDate().isAfter(r1.getBookingDate())

                        || (r2.getBookingDate().equals(r1.getBookingDate())
                        && r2.getReservationId() > r1.getReservationId())) {

                    reservations.set(i, r2);
                    reservations.set(j, r1);
                }
            }
        }

        return reservations;
    }


    public long calculateTodayArrivalsCount() {

        List<Reservation> reservations =
                reservationManager.findAllReservations();

        long count = 0;

        LocalDate today = LocalDate.now();

        for (Reservation reservation : reservations) {

            if (today.equals(reservation.getCheckInDate())
                    && reservation.getStatus()
                    == ReservationStatus.CONFIRMED) {

                count++;
            }
        }

        return count;
    }

    public long calculateTodayDeparturesCount() {

        List<Reservation> reservations =
                reservationManager.findAllReservations();

        long count = 0;
        LocalDate today = LocalDate.now();

        for (Reservation r : reservations) {

            if (today.equals(r.getCheckOutDate())
                    && r.getStatus() == ReservationStatus.CHECKED_IN) {

                count++;
            }
        }

        return count;
    }


    public int calculateCurrentGuestsCount() {

        List<Integer> guestIds = new ArrayList<>();

        for (Reservation r : reservationManager.findAllReservations()) {

            if (r.getStatus() == ReservationStatus.CHECKED_IN) {

                int id = r.getGuest().getUserID();

                if (!guestIds.contains(id)) {
                    guestIds.add(id);
                }
            }
        }

        return guestIds.size();
    }

    public int calculateArrivingGuestsCount() {

        List<Integer> guestIds = new ArrayList<>();

        LocalDate today = LocalDate.now();

        for (Reservation r : reservationManager.findAllReservations()) {

            if (r.getStatus() == ReservationStatus.CONFIRMED
                    && today.equals(r.getCheckInDate())) {

                int id = r.getGuest().getUserID();

                if (!guestIds.contains(id)) {
                    guestIds.add(id);
                }
            }
        }

        return guestIds.size();
    }

    // Show projected room availability for 7 days

    public void displayWeeklyAvailability() {

        List<Room> rooms =
                roomManager.findAllRooms();

        List<Reservation> reservations =
                reservationManager.findAllReservations();

        System.out.println(
                "\n===== WEEKLY ROOM AVAILABILITY =====");

        for (int day = 0; day < 7; day++) {

            LocalDate date = reportDate.plusDays(day);
            int availableCount = 0;

            for (Room room : rooms) {

                boolean booked = false;

                for (Reservation reservation : reservations) {

                    if (reservation.getStatus()
                            == ReservationStatus.CANCELLED) {
                        continue;
                    }

                    if (reservation.getRoom().getRoomId()
                            != room.getRoomId()) {
                        continue;
                    }

                    boolean occupiesDate =
                            !date.isBefore(
                                    reservation.getCheckInDate())
                                    && date.isBefore(
                                    reservation.getCheckOutDate());

                    if (occupiesDate) {
                        booked = true;
                        break;
                    }
                }

                if (!booked) {
                    availableCount++;
                }
            }

            System.out.println(
                    date + " | Available: "
                            + availableCount + "/" + rooms.size()
            );
        }
    }

    // Display complete dashboard

    public void displayDashboard() {

        System.out.println(
                "\n========== HOTEL DASHBOARD ==========");

        System.out.println("Report Date: " + reportDate);

        System.out.println(
                "Scheduled Check-ins: "
                        + calculateCheckInsCount());

        System.out.println(
                "Scheduled Check-outs: "
                        + calculateCheckOutsCount());

        System.out.println(
                "New Bookings: "
                        + calculateNewBookingsCount());

        System.out.println(
                "Cancellations: "
                        + calculateCancellationsCount());

        System.out.println(
                "Total Reservations: "
                        + getTotalReservations());

        System.out.printf(
                "Total Paid Invoice Amount: %.2f EGP%n",
                calculateTotalRevenue());

        displayWeeklyAvailability();

        System.out.println(
                "=====================================\n");
    }
}