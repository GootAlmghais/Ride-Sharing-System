import java.io.File;
import java.io.FileNotFoundException;
import java.util.Scanner;

public class RideSharingSystem implements IRideSharingSystem {

    private RiderList riders;
    private DriverList drivers;
    private RideList rides;

    public RideSharingSystem() {
        riders = new RiderList();
        drivers = new DriverList();
        rides = new RideList();
    }

    // Riders

    public boolean loadRidersFromCSV(String ridersFilePath) {
        try {
            Scanner file = new Scanner(new File(ridersFilePath));
            boolean allLoaded = true;

            while (file.hasNextLine()) {
                String line = file.nextLine().trim();

                if (line.isEmpty()) {
                    continue;
                }

                String[] f = line.split(",");

                try {
                    IRider rider = new Rider(
                            Integer.parseInt(f[0].trim()),
                            f[1].trim(),
                            f[2].trim(),
                            f[3].trim(),
                            f[4].trim()
                    );

                    if (!addRider(rider)) {
                        allLoaded = false;
                    }
                } catch (Exception e) {
                    allLoaded = false;
                }
            }

            file.close();
            return allLoaded;

        } catch (FileNotFoundException e) {
            return false;
        }
    }

    public boolean addRider(IRider rider) {
        if (rider == null ||
                isBlank(rider.getName()) ||
                isBlank(rider.getEmail()) ||
                isBlank(rider.getHomeCity())) {
            return false;
        }

        return riders.add(rider);
    }

    private boolean isBlank(String text) {
        return text == null || text.trim().isEmpty();
    }

    public IRider searchRiderById(int riderId) {
        return riders.findById(riderId);
    }

    public IRider searchRiderByEmail(String email) {
        return riders.findByEmail(email);
    }

    public LinkedList<IRider> searchRidersByName(String fullName) {
        return riders.findByName(fullName);
    }

    public LinkedList<IRider> searchRidersByHomeCity(String homeCity) {
        return riders.findByHomeCity(homeCity);
    }

    public LinkedList<IRider> getAllRiders() {
        return riders.getAll();
    }

    // Load rides

    public boolean loadRidesFromCSV(String ridesFilePath) {
        try {
            Scanner file = new Scanner(new File(ridesFilePath));
            boolean allLoaded = true;

            while (file.hasNextLine()) {
                String[] f = file.nextLine().split(",");

                try {
                    String[] pickup = f[2].split("[/ :]");

                    IDateTime pickupTime = new DateTime(
                            Integer.parseInt(pickup[2]),
                            Integer.parseInt(pickup[0]),
                            Integer.parseInt(pickup[1]),
                            Integer.parseInt(pickup[3]),
                            Integer.parseInt(pickup[4])
                    );

                    String[] dropoff = f[3].split("[/ :]");

                    IDateTime dropoffTime = new DateTime(
                            Integer.parseInt(dropoff[2]),
                            Integer.parseInt(dropoff[0]),
                            Integer.parseInt(dropoff[1]),
                            Integer.parseInt(dropoff[3]),
                            Integer.parseInt(dropoff[4])
                    );

                    int driverId = Integer.parseInt(f[5]);
                    String[] ids = f[6].split(";");

                    boolean scheduled = false;

                    if (f[0].equals("PRIVATE")) {
                        int riderId = Integer.parseInt(ids[0]);

                        scheduled = schedulePrivateRide(
                                f[1], pickupTime, dropoffTime,
                                f[4], riderId, driverId
                        );

                    } else if (f[0].equals("SHARED")) {

                        int[] riderIds = new int[ids.length];

                        for (int i = 0; i < ids.length; i++) {
                            riderIds[i] = Integer.parseInt(ids[i]);
                        }

                        scheduled = scheduleSharedRide(
                                f[1], pickupTime, dropoffTime,
                                f[4], riderIds, driverId
                        );
                    }

                    if (!scheduled) {
                        allLoaded = false;
                    }

                } catch (Exception e) {
                    allLoaded = false;
                }
            }

            file.close();
            return allLoaded;

        } catch (FileNotFoundException e) {
            return false;
        }
    }

    // Remove rider

    public boolean removeRider(int riderId) {

        IRider rider = riders.findById(riderId);

        if (rider == null) {
            return false;
        }

        LinkedList<IRide> allRides =
                rides.getAllAlphabetically();

        if (!allRides.empty()) {
            allRides.findFirst();

            while (true) {
                IRide ride = allRides.retrieve();

                if (ride.hasRider(riderId)) {

                    if (ride instanceof IPrivateRide) {
                        rides.removeRideById(ride.getRideId());

                    } else if (ride instanceof ISharedRide) {

                        ISharedRide sharedRide = (ISharedRide) ride;

                        sharedRide.removeParticipantById(riderId);

                        if (sharedRide.isEmpty()) {
                            rides.removeRideById(ride.getRideId());
                        }
                    }
                }

                if (allRides.last()) {
                    break;
                }

                allRides.findNext();
            }
        }

        return riders.removeById(riderId);
    }

    // Remove driver

    public boolean removeDriver(int driverId) {

        IDriver driver = drivers.findById(driverId);

        if (driver == null) {
            return false;
        }

        LinkedList<IRide> allRides =
                rides.getAllAlphabetically();

        if (!allRides.empty()) {
            allRides.findFirst();

            while (true) {
                IRide ride = allRides.retrieve();

                if (ride.getDriver().getId() == driverId) {
                    rides.removeRideById(ride.getRideId());
                }

                if (allRides.last()) {
                    break;
                }

                allRides.findNext();
            }
        }

        return drivers.removeById(driverId);
    }

    // Ride searches

    public LinkedList<IRide> searchRidesByPickupLocation(
            String pickupLocation) {

        return rides.findByPickupLocation(pickupLocation);
    }

    public LinkedList<IRide> searchRidesByRiderName(
            String riderName) {

        return rides.findByRiderName(riderName);
    }

    public LinkedList<IRider> getSharedRideParticipants(
            String pickupLocation) {

        LinkedList<IRider> result =
                new LinkedList<IRider>();

        LinkedList<IRide> found =
                rides.findByPickupLocation(pickupLocation);

        if (found.empty()) {
            return result;
        }

        found.findFirst();

        while (true) {
            IRide ride = found.retrieve();

            if (ride instanceof ISharedRide) {

                ISharedRide sharedRide = (ISharedRide) ride;

                LinkedList<IRider> participants =
                        sharedRide.getParticipants();

                if (!participants.empty()) {
                    participants.findFirst();

                    while (true) {
                        IRider rider = participants.retrieve();
                        boolean exists = false;

                        if (!result.empty()) {
                            result.findFirst();

                            while (true) {
                                if (result.retrieve().getId()
                                        == rider.getId()) {
                                    exists = true;
                                    break;
                                }

                                if (result.last()) {
                                    break;
                                }

                                result.findNext();
                            }
                        }

                        if (!exists) {
                            result.insert(rider);
                        }

                        if (participants.last()) {
                            break;
                        }

                        participants.findNext();
                    }
                }
            }

            if (found.last()) {
                break;
            }

            found.findNext();
        }

        return result;
    }

    public LinkedList<IRide> getAllRidesAlphabetically() {
        return rides.getAllAlphabetically();
    }

    // =====================================
    // DRIVERS & SCHEDULING
    // =====================================

    // Add driver

    public boolean addDriver(IDriver driver) {

        if (driver == null ||
                isBlank(driver.getName()) ||
                isBlank(driver.getVehiclePlate())) {
            return false;
        }

        return drivers.add(driver);
    }

    // Search driver by ID

    public IDriver searchDriverById(int driverId) {
        return drivers.findById(driverId);
    }

    // Search driver by vehicle plate

    public IDriver searchDriverByVehiclePlate(
            String vehiclePlate) {

        return drivers.findByVehiclePlate(vehiclePlate);
    }

    // Search drivers by vehicle type

    public LinkedList<IDriver> searchDriversByVehicleType(
            VehicleType vehicleType) {

        return drivers.findByVehicleType(vehicleType);
    }

    // Get all drivers

    public LinkedList<IDriver> getAllDrivers() {
        return drivers.getAll();
    }

    // Load drivers from CSV

    public boolean loadDriversFromCSV(
            String driversFilePath) {

        if (isBlank(driversFilePath)) {
            return false;
        }

        boolean allLoaded = true;

        try (java.io.BufferedReader reader =
                java.nio.file.Files.newBufferedReader(
                        java.nio.file.Paths.get(driversFilePath))) {

            String line;

            while ((line = reader.readLine()) != null) {

                if (line.trim().isEmpty()) {
                    continue;
                }

                try {
                    String[] fields = line.split(",", -1);

                    if (fields.length != 5) {
                        allLoaded = false;
                        continue;
                    }

                    IDriver driver = new Driver(
                            Integer.parseInt(fields[0].trim()),
                            fields[1].trim(),
                            fields[2].trim(),
                            fields[3].trim(),
                            VehicleType.valueOf(fields[4].trim())
                    );

                    if (!addDriver(driver)) {
                        allLoaded = false;
                    }

                } catch (IllegalArgumentException ex) {
                    allLoaded = false;
                }
            }

            return allLoaded;

        } catch (java.io.IOException ex) {
            return false;
        }
    }

    // Check overlapping time intervals

    private boolean overlaps(
            IDateTime aStart,
            IDateTime aEnd,
            IDateTime bStart,
            IDateTime bEnd) {

        return aStart.compareTo(bEnd) < 0 &&
                bStart.compareTo(aEnd) < 0;
    }

    // Check scheduling conflicts

    private boolean hasScheduleConflict(
            int driverId,
            int[] riderIds,
            IDateTime start,
            IDateTime end) {

        LinkedList<IRide> existing =
                rides.getAllAlphabetically();

        if (existing.empty()) {
            return false;
        }

        existing.findFirst();

        while (true) {
            IRide ride = existing.retrieve();

            if (overlaps(
                    start,
                    end,
                    ride.getPickupTime(),
                    ride.getDropoffTime())) {

                if (ride.getDriver().getId() == driverId) {
                    return true;
                }

                for (int id : riderIds) {
                    if (ride.hasRider(id)) {
                        return true;
                    }
                }
            }

            if (existing.last()) {
                break;
            }

            existing.findNext();
        }

        return false;
    }

    // Schedule private ride

    public boolean schedulePrivateRide(
            String pickupLocation,
            IDateTime pickupTime,
            IDateTime dropoffTime,
            String dropoffLocation,
            int riderId,
            int driverId) {

        if (isBlank(pickupLocation) ||
                isBlank(dropoffLocation) ||
                pickupTime == null ||
                dropoffTime == null ||
                pickupTime.compareTo(dropoffTime) >= 0) {
            return false;
        }

        IDriver driver = drivers.findById(driverId);
        IRider rider = riders.findById(riderId);

        if (driver == null ||
                rider == null ||
                hasScheduleConflict(
                        driverId,
                        new int[]{riderId},
                        pickupTime,
                        dropoffTime)) {
            return false;
        }

        return rides.addRide(
                new PrivateRide(
                        pickupLocation,
                        pickupTime,
                        dropoffTime,
                        dropoffLocation,
                        driver,
                        rider
                )
        );
    }

    // Schedule shared ride

    public boolean scheduleSharedRide(
            String pickupLocation,
            IDateTime pickupTime,
            IDateTime dropoffTime,
            String dropoffLocation,
            int[] riderIds,
            int driverId) {

        if (isBlank(pickupLocation) ||
                isBlank(dropoffLocation) ||
                pickupTime == null ||
                dropoffTime == null ||
                pickupTime.compareTo(dropoffTime) >= 0 ||
                riderIds == null ||
                riderIds.length == 0) {
            return false;
        }

        IDriver driver = drivers.findById(driverId);

        if (driver == null) {
            return false;
        }

        IRider[] participants = new IRider[riderIds.length];

        for (int i = 0; i < riderIds.length; i++) {

            participants[i] = riders.findById(riderIds[i]);

            if (participants[i] == null) {
                return false;
            }

            for (int j = 0; j < i; j++) {
                if (riderIds[i] == riderIds[j]) {
                    return false;
                }
            }
        }

        if (hasScheduleConflict(
                driverId,
                riderIds,
                pickupTime,
                dropoffTime)) {
            return false;
        }

        SharedRide ride = new SharedRide(
                pickupLocation,
                pickupTime,
                dropoffTime,
                dropoffLocation,
                driver
        );

        for (IRider rider : participants) {
            if (!ride.addParticipant(rider)) {
                return false;
            }
        }

        return rides.addRide(ride);
    }
}