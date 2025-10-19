package flight;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;

/**
 * Encapsulates validation rules for two-way flight searches and stores the last
 * successful request. No external persistence or UI logic lives here (assignment notes 1 and 4).
 */
public class FlightSearch {
   private static final DateTimeFormatter DATE_FORMATTER =
         DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);

   private static final String[] VALID_AIRPORTS = {"syd", "mel", "lax", "cdg", "del", "pvg", "doh"};

   private String  departureDate;
   private String  departureAirportCode;
   private boolean emergencyRowSeating;
   private String  returnDate;
   private String  destinationAirportCode; 
   private String  seatingClass;
   private int     adultPassengerCount;
   private int     childPassengerCount;
   private int     infantPassengerCount;

   /**
    * Validates the supplied search criteria against the eleven assignment conditions.
    * When every validation passes, the object captures the provided parameters so that
    * subsequent calls can observe the latest successful search (assignment note 7).
    *
    * @return {@code true} when the parameters satisfy every constraint, otherwise {@code false}.
    */
   public boolean runFlightSearch(String departureDate,    String departureAirportCode,   boolean emergencyRowSeating,
                                  String returnDate,       String destinationAirportCode, String seatingClass,
                                  int adultPassengerCount, int childPassengerCount,       int infantPassengerCount) {
      // Defensive null/blank checks protect the downstream validation steps.
      if (departureDate == null || departureDate.trim().isEmpty()
            || departureAirportCode == null || departureAirportCode.trim().isEmpty()
            || returnDate == null || returnDate.trim().isEmpty()
            || destinationAirportCode == null || destinationAirportCode.trim().isEmpty()
            || seatingClass == null || seatingClass.trim().isEmpty()) {
         return false;
      }

      String departureDateClean = departureDate.trim();
      String returnDateClean = returnDate.trim();
      String departureAirportCodeClean = departureAirportCode.trim();
      String destinationAirportCodeClean = destinationAirportCode.trim();
      String seatingClassClean = seatingClass.trim();

      // Condition 11: departure/destination airports must exist and be different.
      if (!isValidAirport(departureAirportCodeClean) || !isValidAirport(destinationAirportCodeClean)
            || departureAirportCodeClean.equals(destinationAirportCodeClean)) {
         return false;
      }

      // Condition 9: seating class must match the supported set.
      if (!isValidSeatingClass(seatingClassClean)) {
         return false;
      }

      // Condition 10: emergency rows are limited to economy seating.
      if (emergencyRowSeating && !"economy".equals(seatingClassClean)) {
         return false;
      }

      // Reject obviously invalid counts even before checking the aggregate limits.
      if (adultPassengerCount < 0 || childPassengerCount < 0 || infantPassengerCount < 0) {
         return false;
      }

      // Condition 1: total passengers must be between 1 and 9 inclusively.
      int totalPassengers = adultPassengerCount + childPassengerCount + infantPassengerCount;
      if (totalPassengers < 1 || totalPassengers > 9) {
         return false;
      }

      // Conditions 2 and 3: children and infants cannot be placed in emergency rows.
      if (emergencyRowSeating && (childPassengerCount > 0 || infantPassengerCount > 0)) {
         return false;
      }

      // Condition 2 (first class) and 3 (business class) additional cabin restrictions.
      if ("first".equals(seatingClassClean) && childPassengerCount > 0) {
         return false;
      }

      if ("business".equals(seatingClassClean) && infantPassengerCount > 0) {
         return false;
      }

      if (childPassengerCount > 0) {
         // Condition 4: at least one adult and no more than two children per adult.
         if (adultPassengerCount == 0 || childPassengerCount > adultPassengerCount * 2) {
            return false;
         }
      }

      if (infantPassengerCount > 0) {
         // Condition 5: at least one adult and a single infant per adult.
         if (adultPassengerCount == 0 || infantPassengerCount > adultPassengerCount) {
            return false;
         }
      }

      LocalDate departureLocalDate;
      LocalDate returnLocalDate;
      try {
         // Condition 7: strict parsing enforces the required DD/MM/YYYY format and calendar rules.
         departureLocalDate = LocalDate.parse(departureDateClean, DATE_FORMATTER);
         returnLocalDate = LocalDate.parse(returnDateClean, DATE_FORMATTER);
      } catch (DateTimeParseException ex) {
         return false;
      }

      // Condition 6: departures must not be in the past relative to the call date.
      LocalDate today = LocalDate.now();
      if (departureLocalDate.isBefore(today)) {
         return false;
      }

      // Condition 8: the return leg cannot precede the departure leg.
      if (returnLocalDate.isBefore(departureLocalDate)) {
         return false;
      }

      // All validation has passed; persist the supplied values for later retrieval (notes 1 and 7).
      this.departureDate            = departureDateClean;
      this.departureAirportCode     = departureAirportCodeClean;
      this.emergencyRowSeating      = emergencyRowSeating;
      this.returnDate               = returnDateClean;
      this.destinationAirportCode   = destinationAirportCodeClean;
      this.seatingClass             = seatingClassClean;
      this.adultPassengerCount      = adultPassengerCount;
      this.childPassengerCount      = childPassengerCount;
      this.infantPassengerCount     = infantPassengerCount;

      return true;
   }

   /** Condition 11 helper: airport codes must match the approved list. */
   private boolean isValidAirport(String code) {
      for (String airport : VALID_AIRPORTS) {
         if (airport.equals(code)) {
            return true;
         }
      }
      return false;
   }

   /** Condition 9 helper: validates that the seating class is one of the supported options. */
   private boolean isValidSeatingClass(String seatingClass) {
      return "economy".equals(seatingClass)
            || "premium economy".equals(seatingClass)
            || "business".equals(seatingClass)
            || "first".equals(seatingClass);
   }
}
