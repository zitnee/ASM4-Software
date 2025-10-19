package flight;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.junit.jupiter.api.Test;

/**
 * JUnit 5 test suite that exercises every numbered validation rule.
 * Each test verifies both the returned boolean and the persistence of the class attributes.
 */
public class FlightSearchTest {

   private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("dd/MM/uuuu");

   private static String format(LocalDate date) {
      return date.format(FORMATTER);
   }

   /**
    * Seeds a new {@link FlightSearch} with a known-valid search so failed scenarios can
    * demonstrate that the object state is left untouched.
    */
   private FlightSearch newFlightSearch() {
      FlightSearch flightSearch = new FlightSearch();
      // force a successful state to later verify that invalid calls do not mutate it
      LocalDate departure = LocalDate.now().plusDays(30);
      LocalDate returning = departure.plusDays(5);
      boolean seeded = flightSearch.runFlightSearch(
            format(departure), "syd", false, format(returning), "mel", "economy",
            2, 0, 0);
      assertTrue(seeded, "Baseline seeding for state verification must succeed");
      return flightSearch;
   }

   private boolean runFlightSearch(FlightSearch flightSearch,
                                   String departureDate,    String departureAirportCode,   boolean emergencyRowSeating,
                                   String returnDate,       String destinationAirportCode, String seatingClass,
                                   int adultPassengerCount, int childPassengerCount,       int infantPassengerCount) {
      return flightSearch.runFlightSearch(departureDate, departureAirportCode, emergencyRowSeating, returnDate,
                                          destinationAirportCode, seatingClass, adultPassengerCount,
                                          childPassengerCount, infantPassengerCount);
   }

   /**
    * Captures the current internal state via reflection so we can compare before/after values.
    */
   private FlightSearchState captureState(FlightSearch flightSearch) {
      return new FlightSearchState(
            (String) getField(flightSearch, "departureDate"),
            (String) getField(flightSearch, "departureAirportCode"),
            (Boolean) getField(flightSearch, "emergencyRowSeating"),
            (String) getField(flightSearch, "returnDate"),
            (String) getField(flightSearch, "destinationAirportCode"),
            (String) getField(flightSearch, "seatingClass"),
            (Integer) getField(flightSearch, "adultPassengerCount"),
            (Integer) getField(flightSearch, "childPassengerCount"),
            (Integer) getField(flightSearch, "infantPassengerCount"));
   }

   /** Convenience builder for expected state values used in assertions. */
   private FlightSearchState state(String departureDate, String departureAirportCode, boolean emergencyRowSeating,
                                   String returnDate, String destinationAirportCode, String seatingClass,
                                   int adultPassengerCount, int childPassengerCount, int infantPassengerCount) {
      return new FlightSearchState(departureDate, departureAirportCode, emergencyRowSeating, returnDate,
            destinationAirportCode, seatingClass, adultPassengerCount, childPassengerCount, infantPassengerCount);
   }

   /** Wrapper around {@link Assertions#assertTrue} that includes the diff when state mismatches. */
   private void assertStateEquals(FlightSearchState expected, FlightSearchState actual, String message) {
      assertTrue(expected.equals(actual),
            message + " expected=" + expected + " actual=" + actual);
   }

   /**
    * Ensures a failing validation returns {@code false} and leaves every attribute unchanged.
    */
   private void assertInvalidUpdate(String scenarioDescription,
                                     String departureDate,    String departureAirportCode,   boolean emergencyRowSeating,
                                     String returnDate,       String destinationAirportCode, String seatingClass,
                                     int adultPassengerCount, int childPassengerCount,       int infantPassengerCount,
                                     String rejectionMessage) {
      FlightSearch flightSearch = newFlightSearch();
      FlightSearchState before = captureState(flightSearch);
      assertStateEquals(before, captureState(flightSearch), "Precondition failed: " + scenarioDescription);

      boolean result = runFlightSearch(flightSearch, departureDate, departureAirportCode, emergencyRowSeating, returnDate,
            destinationAirportCode, seatingClass, adultPassengerCount, childPassengerCount, infantPassengerCount);
      assertFalse(result, rejectionMessage);

      FlightSearchState after = captureState(flightSearch);
      assertStateEquals(before, after, "State must remain unchanged: " + scenarioDescription);
   }

   /**
    * Ensures a passing validation returns {@code true} and persists the supplied values.
    */
   private void assertValidUpdate(String scenarioDescription,
                                  String departureDate,    String departureAirportCode,   boolean emergencyRowSeating,
                                  String returnDate,       String destinationAirportCode, String seatingClass,
                                  int adultPassengerCount, int childPassengerCount,       int infantPassengerCount,
                                  String acceptanceMessage) {
      FlightSearch flightSearch = newFlightSearch();
      FlightSearchState before = captureState(flightSearch);
      assertStateEquals(before, captureState(flightSearch), "Precondition failed: " + scenarioDescription);

      boolean result = runFlightSearch(flightSearch, departureDate, departureAirportCode, emergencyRowSeating, returnDate,
            destinationAirportCode, seatingClass, adultPassengerCount, childPassengerCount, infantPassengerCount);
      assertTrue(result, acceptanceMessage);

      FlightSearchState after = captureState(flightSearch);
      assertTrue(!before.equals(after), "State should change after " + scenarioDescription);

      FlightSearchState expected = state(departureDate, departureAirportCode, emergencyRowSeating, returnDate,
            destinationAirportCode, seatingClass, adultPassengerCount, childPassengerCount, infantPassengerCount);
      assertStateEquals(expected, after, "Updated state mismatch for " + scenarioDescription);
   }

   /** Reflection utility so tests can inspect private members without modifying production code. */
   private Object getField(FlightSearch flightSearch, String fieldName) {
      try {
         var field = FlightSearch.class.getDeclaredField(fieldName);
         field.setAccessible(true);
         return field.get(flightSearch);
      } catch (ReflectiveOperationException ex) {
         throw new AssertionError("Failed to inspect FlightSearch field " + fieldName, ex);
      }
   }

   /**
    * Value object that makes before/after comparisons readable in assertions.
    */
   private static final class FlightSearchState {
      private final String  departureDate;
      private final String  departureAirportCode;
      private final boolean emergencyRowSeating;
      private final String  returnDate;
      private final String  destinationAirportCode;
      private final String  seatingClass;
      private final int     adultPassengerCount;
      private final int     childPassengerCount;
      private final int     infantPassengerCount;

      private FlightSearchState(String departureDate, String departureAirportCode, boolean emergencyRowSeating,
                                String returnDate, String destinationAirportCode, String seatingClass,
                                int adultPassengerCount, int childPassengerCount, int infantPassengerCount) {
         this.departureDate = departureDate;
         this.departureAirportCode = departureAirportCode;
         this.emergencyRowSeating = emergencyRowSeating;
         this.returnDate = returnDate;
         this.destinationAirportCode = destinationAirportCode;
         this.seatingClass = seatingClass;
         this.adultPassengerCount = adultPassengerCount;
         this.childPassengerCount = childPassengerCount;
         this.infantPassengerCount = infantPassengerCount;
      }

      @Override
      public boolean equals(Object obj) {
         if (this == obj) {
            return true;
         }
         if (!(obj instanceof FlightSearchState other)) {
            return false;
         }
         return Objects.equals(departureDate, other.departureDate)
               && Objects.equals(departureAirportCode, other.departureAirportCode)
               && emergencyRowSeating == other.emergencyRowSeating
               && Objects.equals(returnDate, other.returnDate)
               && Objects.equals(destinationAirportCode, other.destinationAirportCode)
               && Objects.equals(seatingClass, other.seatingClass)
               && adultPassengerCount == other.adultPassengerCount
               && childPassengerCount == other.childPassengerCount
               && infantPassengerCount == other.infantPassengerCount;
      }

      @Override
      public int hashCode() {
         return Objects.hash(departureDate, departureAirportCode, emergencyRowSeating, returnDate,
               destinationAirportCode, seatingClass, adultPassengerCount, childPassengerCount, infantPassengerCount);
      }

      @Override
      public String toString() {
         return "FlightSearchState{departureDate='" + departureDate + "', departureAirportCode='" + departureAirportCode
               + "', emergencyRowSeating=" + emergencyRowSeating + ", returnDate='" + returnDate
               + "', destinationAirportCode='" + destinationAirportCode + "', seatingClass='" + seatingClass
               + "', adultPassengerCount=" + adultPassengerCount + ", childPassengerCount=" + childPassengerCount
               + ", infantPassengerCount=" + infantPassengerCount + "}";
      }
   }

   @Test
   void testCondition1_totalPassengerLimits() {
      LocalDate departure = LocalDate.now().plusDays(7);
      LocalDate returning = departure.plusDays(5);

      // Condition 1: total passengers must stay within 1..9 and counts cannot go negative.
      assertInvalidUpdate("total passengers below minimum",
            format(departure), "syd", false, format(returning), "mel", "economy",
            0, 0, 0,
            "Total passengers below minimum should be rejected");

      assertInvalidUpdate("negative child passenger count",
            format(departure), "syd", false, format(returning), "mel", "economy",
            5, -1, 0,
            "Negative child passenger count must be rejected");

      assertInvalidUpdate("negative infant passenger count",
            format(departure), "syd", false, format(returning), "mel", "economy",
            5, 0, -1,
            "Negative infant passenger count must be rejected");

      assertValidUpdate("total passengers at upper bound",
            format(departure), "syd", false, format(returning), "mel", "economy",
            9, 0, 0,
            "Total passengers at upper bound should be accepted");
   }

   @Test
   void testCondition2_childSeatingRestrictions() {
      LocalDate departure = LocalDate.now().plusDays(10);
      LocalDate returning = departure.plusDays(4);

      // Condition 2: children cannot be placed in emergency rows or first-class cabins.
      assertInvalidUpdate("child assigned to emergency row seating",
            format(departure), "syd", true, format(returning), "mel", "economy",
            2, 1, 0,
            "Children cannot be placed in emergency row seating");

      assertInvalidUpdate("child assigned to first class seating",
            format(departure), "syd", false, format(returning), "mel", "first",
            2, 1, 0,
            "Children cannot be booked in first class");
   }

   @Test
   void testCondition3_infantSeatingRestrictions() {
      LocalDate departure = LocalDate.now().plusDays(12);
      LocalDate returning = departure.plusDays(6);

      // Condition 3: infants are prohibited from emergency rows and business class.
      assertInvalidUpdate("infant assigned to emergency row seating",
            format(departure), "syd", true, format(returning), "mel", "economy",
            2, 0, 1,
            "Infants cannot be seated in emergency rows");

      assertInvalidUpdate("infant assigned to business class seating",
            format(departure), "syd", false, format(returning), "mel", "business",
            1, 0, 1,
            "Infants cannot be booked in business class");
   }

   @Test
   void testCondition4_childrenMustSitBesideAdult() {
      LocalDate departure = LocalDate.now().plusDays(9);
      LocalDate returning = departure.plusDays(3);

      // Condition 4: children require adjacent adults, capped at two per adult.
      assertInvalidUpdate("children travelling without an accompanying adult",
            format(departure), "syd", false, format(returning), "mel", "economy",
            0, 1, 0,
            "At least one adult is required when children travel");

      assertValidUpdate("maximum two children per adult",
            format(departure), "syd", false, format(returning), "mel", "economy",
            1, 2, 0,
            "Up to two children per adult should be accepted");
   }

   @Test
   void testCondition5_infantsRequireAdultLap() {
      LocalDate departure = LocalDate.now().plusDays(11);
      LocalDate returning = departure.plusDays(4);

      // Condition 5: infants must be paired one-to-one with travelling adults.
      assertInvalidUpdate("infants travelling without an accompanying adult",
            format(departure), "syd", false, format(returning), "mel", "economy",
            0, 0, 1,
            "Infants must have an accompanying adult");

      assertValidUpdate("exactly one infant per adult",
            format(departure), "syd", false, format(returning), "mel", "economy",
            1, 0, 1,
            "Exactly one infant per adult should be accepted");
   }

   @Test
   void testCondition6_departureDateNotInPast() {
      LocalDate today = LocalDate.now();
      LocalDate departureInPast = today.minusDays(1);
      LocalDate futureReturn = today.plusDays(5);
      LocalDate sameDayReturn = today.plusDays(2);

      // Condition 6: departures must not be in the past relative to the execution date.
      assertInvalidUpdate("departure date in the past",
            format(departureInPast), "syd", false, format(futureReturn), "mel", "economy",
            1, 0, 0,
            "Departure dates in the past must be rejected");

      assertValidUpdate("departure on the current day",
            format(today), "syd", false, format(sameDayReturn), "mel", "economy",
            1, 0, 0,
            "Departures on the current day should be accepted");
   }

   @Test
   void testCondition7_datesMustBeStrictlyValid() {
      LocalDate returnDate = LocalDate.now().plusDays(10);

      // Condition 7: strict date parsing rejects impossible calendar combinations.
      assertInvalidUpdate("invalid day and month combination",
            "32/01/2030", "syd", false, format(returnDate), "mel", "economy",
            1, 0, 0,
            "Invalid day/month combinations must be rejected");

      assertInvalidUpdate("invalid leap year date",
            "29/02/2030", "syd", false, format(returnDate.plusDays(5)), "mel", "economy",
            1, 0, 0,
            "Non-leap-year February 29th must be rejected");
   }

   @Test
   void testCondition8_returnDateOnOrAfterDeparture() {
      LocalDate departure = LocalDate.now().plusDays(8);
      LocalDate returnBefore = departure.minusDays(1);
      LocalDate returnSameDay = departure;

      // Condition 8: the return leg cannot occur before the departure leg.
      assertInvalidUpdate("return date before departure",
            format(departure), "syd", false, format(returnBefore), "mel", "economy",
            1, 0, 0,
            "Return date before departure must be rejected");

      assertValidUpdate("return on the same day",
            format(departure), "syd", false, format(returnSameDay), "mel", "economy",
            1, 0, 0,
            "Return on the same day should be accepted");
   }

   @Test
   void testCondition9_validSeatingClassesOnly() {
      LocalDate departure = LocalDate.now().plusDays(6);
      LocalDate returning = departure.plusDays(4);

      // Condition 9: only the prescribed seating classes are valid.
      assertInvalidUpdate("unrecognised seating class",
            format(departure), "syd", false, format(returning), "mel", "luxury",
            1, 0, 0,
            "Unknown seating classes must be rejected");

      assertValidUpdate("premium economy seating class",
            format(departure), "syd", false, format(returning), "mel", "premium economy",
            1, 0, 0,
            "Premium economy should be accepted");
   }

   @Test
   void testCondition10_emergencyRowsRestrictedToEconomy() {
      LocalDate departure = LocalDate.now().plusDays(13);
      LocalDate returning = departure.plusDays(5);

      // Condition 10: emergency rows are reserved for economy bookings.
      assertInvalidUpdate("emergency row requested for business class",
            format(departure), "syd", true, format(returning), "mel", "business",
            1, 0, 0,
            "Emergency rows should be rejected for non-economy classes");

      assertValidUpdate("emergency row requested for economy class",
            format(departure), "syd", true, format(returning), "mel", "economy",
            1, 0, 0,
            "Emergency rows should be permitted for economy when otherwise valid");
   }

   @Test
   void testCondition11_airportCodesMustBeValidAndDifferent() {
      LocalDate departure = LocalDate.now().plusDays(14);
      LocalDate returning = departure.plusDays(5);

      // Condition 11: departure/destination airports must be on the approved list and distinct.
      assertInvalidUpdate("unknown departure airport code",
            format(departure), "abc", false, format(returning), "mel", "economy",
            1, 0, 0,
            "Unknown departure airport codes must be rejected");

      assertInvalidUpdate("identical departure and destination airport codes",
            format(departure), "syd", false, format(returning), "syd", "economy",
            1, 0, 0,
            "Departure and destination cannot be identical");
   }

   @Test
   void testValidScenarios_coveringCommonCombinations() {
      LocalDate departure = LocalDate.now().plusDays(15);
      LocalDate returning = departure.plusDays(7);

      // Regression coverage: confirm legitimate multi-passenger mixes still succeed.
      assertValidUpdate("all adults in economy cabin",
            format(departure), "syd", false, format(returning), "mel", "economy",
            2, 0, 0,
            "Basic economy booking with adults only should be accepted");

      assertValidUpdate("family with sufficient adults for children",
            format(departure), "mel", false, format(returning), "pvg", "economy",
            2, 4, 0,
            "Children paired with sufficient adults should be accepted");

      assertValidUpdate("infants seated on accompanying adults",
            format(departure), "lax", false, format(returning), "cdg", "economy",
            3, 0, 3,
            "Infants matched to adults should be accepted");

      assertValidUpdate("adult-only premium cabin booking",
            format(departure), "del", false, format(returning), "doh", "business",
            1, 0, 0,
            "Adult-only premium cabin bookings should be accepted");
   }

   /**
    * Lightweight console runner (assignment note 4) so the suite can execute without the
    * full JUnit platform on the classpath.
    */
   public static void main(String[] args) {
      FlightSearchTest suite = new FlightSearchTest();
      List<String> failures = new ArrayList<>();
      int executed = 0;

      for (Method method : FlightSearchTest.class.getDeclaredMethods()) {
         if (method.isAnnotationPresent(Test.class) && method.getParameterCount() == 0) {
            method.setAccessible(true);
            try {
               method.invoke(suite);
               executed++;
            } catch (InvocationTargetException ex) {
               Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
               failures.add(method.getName() + " failed: " + cause);
            } catch (ReflectiveOperationException ex) {
               failures.add(method.getName() + " failed: " + ex);
            }
         }
      }

      if (failures.isEmpty()) {
         System.out.println("Executed " + executed + " FlightSearch tests successfully.");
      } else {
         System.err.println("Executed " + executed + " FlightSearch tests with failures:");
         failures.forEach(System.err::println);
         throw new AssertionError("Some tests failed. See stderr for details.");
      }
   }
}
