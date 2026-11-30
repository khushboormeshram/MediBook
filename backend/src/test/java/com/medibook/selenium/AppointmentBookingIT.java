
package com.medibook.selenium;

import java.net.HttpURLConnection;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.URL;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneOffset;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.MethodOrderer;

import org.openqa.selenium.By;
import org.openqa.selenium.ElementClickInterceptedException;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;

import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class AppointmentBookingIT {

    private static final String BASE_URL = "http://localhost:5173";

    private static final String PATIENT_EMAIL = "patient@medibook.local";
    private static final String PATIENT_PASSWORD = "password";

    private static final ObjectMapper JSON = new ObjectMapper();

    private static WebDriver driver;
    private static WebDriverWait wait;

    private static final By LOGIN_BUTTON = By.xpath("//header//button[normalize-space()='Log in']");

    private static final By EMAIL_INPUT = By.cssSelector(".auth-modal input[name='email']");

    private static final By PASSWORD_INPUT = By.cssSelector(".auth-modal input[name='password']");

    private static final By AUTH_MODAL = By.cssSelector(".auth-modal");

    private static final By TOAST = By.cssSelector(".toast");

    private static final By DOCTOR_CARDS = By.cssSelector(".doctor-card");

    private static final By VIEW_PROFILE_BUTTON =
            By.xpath(".//div[contains(@class,'doctor-card-foot')]//button[contains(normalize-space(),'View profile')]");

    private static final By DATE_INPUT = By.cssSelector(".doctor-modal .slot-heading input[type='date']");

    private static final By SLOT_BUTTONS = By.cssSelector(".doctor-modal .slot-grid .slot-btn");

    @BeforeAll
    static void startBrowser() throws InterruptedException {

        waitForApplication();

        ChromeOptions options = new ChromeOptions();

        options.addArguments(
                "--window-size=1440,1100",
                "--disable-gpu");

        // Keep Chrome open after Maven exits.
        options.setExperimentalOption("detach", true);

        driver = new ChromeDriver(options);

        wait = new WebDriverWait(driver, Duration.ofSeconds(30));
        wait.pollingEvery(Duration.ofMillis(200));
    }

    private static void waitForApplication() throws InterruptedException {

        long endTime = System.currentTimeMillis() + 45000;

        while (System.currentTimeMillis() < endTime) {

            try {

                HttpURLConnection connection = (HttpURLConnection) new URL(BASE_URL).openConnection();

                connection.setRequestMethod("GET");
                connection.setConnectTimeout(2000);
                connection.setReadTimeout(2000);

                int responseCode = connection.getResponseCode();

                connection.disconnect();

                if (responseCode >= 200 && responseCode < 500) {
                    return;
                }

            } catch (Exception ignored) {
                // Continue waiting while frontend starts.
            }

            Thread.sleep(1000);
        }

        throw new AssertionError(
                "Frontend is not reachable at " + BASE_URL
                        + ". Start frontend using npm run dev "
                        + "and ensure Spring Boot backend is running.");
    }

    @BeforeEach
    void openCleanApplication() {

        driver.get(BASE_URL);

        ((JavascriptExecutor) driver).executeScript(
                "window.localStorage.clear();"
                        + "window.sessionStorage.clear();");

        driver.navigate().refresh();

        wait.until(ExpectedConditions.visibilityOfElementLocated(LOGIN_BUTTON));
        wait.until(ExpectedConditions.elementToBeClickable(LOGIN_BUTTON));
    }

    @AfterAll
    static void closeBrowser() {
        // Intentionally do not call driver.quit().
        // Chrome remains open for manual inspection.
    }

    // TEST 1: INVALID PATIENT LOGIN

    @Test
    @Order(1)
    void patientCannotLogInWithWrongPassword() throws InterruptedException {

        System.out.println("TEST 1: Invalid patient login started.");

        wait.until(ExpectedConditions.elementToBeClickable(LOGIN_BUTTON)).click();

        wait.until(ExpectedConditions.visibilityOfElementLocated(AUTH_MODAL));

        WebElement emailField = wait.until(ExpectedConditions.visibilityOfElementLocated(EMAIL_INPUT));

        emailField.clear();
        emailField.sendKeys(PATIENT_EMAIL);

        WebElement passwordField = wait.until(ExpectedConditions.visibilityOfElementLocated(PASSWORD_INPUT));

        passwordField.clear();
        passwordField.sendKeys("wrong-password");

        By submitButton = By.cssSelector(".auth-modal form .auth-submit");

        wait.until(ExpectedConditions.elementToBeClickable(submitButton)).click();

        // Wait for authentication error feedback.
        wait.until(driver -> !driver.findElements(TOAST).isEmpty());

        assertFalse(
                hasAuthenticatedSession(),
                "Incorrect password must not create an authenticated session.");

        assertTrue(
                !driver.findElements(AUTH_MODAL).isEmpty(),
                "Login modal should remain open after invalid credentials.");

        System.out.println("Invalid login verified successfully.");

        // 15-second demonstration pause.
        System.out.println("Waiting 15 seconds before valid login...");

        Thread.sleep(15000);
    }

    // TEST 2: VALID LOGIN + APPOINTMENT BOOKING

    @Test
    @Order(2)
    void patientCanLogInAndBookAppointment() {

        System.out.println("TEST 2: Valid patient login started.");

        // Perform valid patient login.
        logInAsDevelopmentPatient();

        assertTrue(
                hasAuthenticatedSession(),
                "Patient should have an authenticated browser session.");

        assertTrue(
                driver.getCurrentUrl().equals(BASE_URL)
                        || driver.getCurrentUrl().equals(BASE_URL + "/"),
                "Patient should remain on the home page after login.");

        assertTrue(
                driver.findElements(AUTH_MODAL).isEmpty(),
                "Login modal should close after successful login.");

        System.out.println("Valid patient login passed.");

        // Start appointment booking after successful login.
        System.out.println("Appointment booking started.");

        wait.until(ExpectedConditions.visibilityOfElementLocated(DOCTOR_CARDS));

        String bookedDoctor = findDoctorWithAvailableSlotAndBook();

        assertNotNull(
                bookedDoctor,
                "An appointment should be booked with an available doctor.");

        assertFalse(
                bookedDoctor.isBlank(),
                "Booked doctor name should not be empty.");

        System.out.println(
                "Appointment booking passed for: " + bookedDoctor);
    }

    // COMMON PATIENT LOGIN METHOD

    private void logInAsDevelopmentPatient() {

        wait.until(ExpectedConditions.elementToBeClickable(LOGIN_BUTTON)).click();

        wait.until(ExpectedConditions.visibilityOfElementLocated(AUTH_MODAL));

        WebElement emailField = wait.until(ExpectedConditions.visibilityOfElementLocated(EMAIL_INPUT));

        emailField.clear();
        emailField.sendKeys(PATIENT_EMAIL);

        WebElement passwordField = wait.until(ExpectedConditions.visibilityOfElementLocated(PASSWORD_INPUT));

        passwordField.clear();
        passwordField.sendKeys(PATIENT_PASSWORD);

        By submitButton = By.cssSelector(".auth-modal form .auth-submit");

        wait.until(ExpectedConditions.elementToBeClickable(submitButton)).click();

        try {

            // Wait for successful authentication.
            wait.until(driver -> hasAuthenticatedSession());

            // Successful login should close the modal.
            wait.until(
                    ExpectedConditions.invisibilityOfElementLocated(AUTH_MODAL));

            // Patient should remain on the home page.
            wait.until(driver -> driver.getCurrentUrl().equals(BASE_URL)
                    || driver.getCurrentUrl().equals(BASE_URL + "/"));

        } catch (TimeoutException exception) {

            String currentUrl = driver.getCurrentUrl();

            String toastMessage = "";

            if (!driver.findElements(TOAST).isEmpty()) {
                toastMessage = driver.findElement(TOAST).getText();
            }

            boolean modalVisible = !driver.findElements(AUTH_MODAL).isEmpty();

            throw new AssertionError(
                    "Patient login failed. "
                            + "Authenticated session: " + hasAuthenticatedSession()
                            + ". Login modal visible: " + modalVisible
                            + ". Current URL: " + currentUrl
                            + ". Toast: " + toastMessage,
                    exception);
        }
    }

    // CHECK AUTHENTICATED SESSION

    private boolean hasAuthenticatedSession() {

        Object authenticated = ((JavascriptExecutor) driver).executeScript(
                "return Boolean("
                        + "localStorage.getItem('medibook_token')"
                        + " && localStorage.getItem('medibook_user')"
                        + ");");

        return Boolean.TRUE.equals(authenticated);
    }

    // FIND DOCTOR AND BOOK AVAILABLE SLOT

    /** A doctor shown on the home page and the first date on which they have free slots. */
    private record DoctorWithSlots(String name, LocalDate date) {
    }

    private String findDoctorWithAvailableSlotAndBook() {

        wait.until(ExpectedConditions.visibilityOfElementLocated(DOCTOR_CARDS));

        // Ask the API which doctor has free slots before opening any dialog,
        // so the test never opens a doctor whose dialog shows no slots.
        DoctorWithSlots target = findDoctorWithSlotsViaApi();

        System.out.println("Doctor with free slots: " + target.name() + " on " + target.date());

        // The home page features only three doctors (which three can change),
        // so open the full list where every doctor has a card.
        openAllDoctorsList();

        openDoctorProfile(target.name());

        System.out.println("Opened profile of " + target.name() + " via View profile button.");

        // The dialog opens on its default date; switch only if the free slots are on another day.
        if (!target.date().equals(dialogDefaultDate())) {
            changeAppointmentDate(target.date());
        }

        wait.until(ExpectedConditions.visibilityOfElementLocated(SLOT_BUTTONS));

        WebElement firstAvailableSlot = driver.findElements(SLOT_BUTTONS).get(0);

        wait.until(ExpectedConditions.elementToBeClickable(firstAvailableSlot));

        firstAvailableSlot.click();

        try {
            wait.until(ExpectedConditions.invisibilityOfElementLocated(
                    By.cssSelector(".doctor-modal")));
        } catch (TimeoutException exception) {
            String toast = driver.findElements(TOAST).isEmpty() ? "" : driver.findElement(TOAST).getText();
            throw new AssertionError("Booking with " + target.name() + " on " + target.date()
                    + " did not complete. Toast: " + toast, exception);
        }

        return target.name();
    }

    /** Opens "View all doctors" and waits until the doctor list has finished rendering. */
    private void openAllDoctorsList() {

        By viewAllDoctors = By.xpath("//a[contains(normalize-space(),'View all doctors')]");

        WebElement link = wait.until(ExpectedConditions.presenceOfElementLocated(viewAllDoctors));

        ((JavascriptExecutor) driver).executeScript("arguments[0].click();", link);

        wait.until(driver -> driver.getCurrentUrl().endsWith("/doctors"));

        By listingCards = By.cssSelector(".listing-grid .doctor-card");

        wait.until(ExpectedConditions.visibilityOfElementLocated(listingCards));

        // Wait until the card count stops changing (the list re-renders after loading).
        wait.until(driver -> {
            int before = driver.findElements(listingCards).size();
            pause(500);
            return before > 0 && before == driver.findElements(listingCards).size();
        });
    }

    /**
     * Clicks the "View profile" button on the named doctor's card and waits for
     * the doctor dialog. Retries if a re-render swallowed the click.
     */
    private void openDoctorProfile(String doctorName) {

        By card = By.xpath("//div[contains(@class,'listing-grid')]//article[contains(@class,'doctor-card')]"
                + "[.//div[contains(@class,'doctor-card-info')]/h3[normalize-space()=\"" + doctorName + "\"]]");

        By modal = By.cssSelector(".doctor-modal");

        for (int attempt = 1; attempt <= 3; attempt++) {

            WebElement viewProfileButton = wait.until(ExpectedConditions.presenceOfElementLocated(card))
                    .findElement(VIEW_PROFILE_BUTTON);

            ((JavascriptExecutor) driver).executeScript(
                    "arguments[0].scrollIntoView({block: 'center', behavior: 'instant'});", viewProfileButton);

            wait.until(ExpectedConditions.elementToBeClickable(viewProfileButton));

            try {
                viewProfileButton.click();
            } catch (ElementClickInterceptedException | org.openqa.selenium.StaleElementReferenceException e) {
                // A toast overlapped the button or the list re-rendered; click via JavaScript.
                ((JavascriptExecutor) driver).executeScript(
                        "arguments[0].click();",
                        wait.until(ExpectedConditions.presenceOfElementLocated(card)).findElement(VIEW_PROFILE_BUTTON));
            }

            try {
                new WebDriverWait(driver, Duration.ofSeconds(5))
                        .until(ExpectedConditions.visibilityOfElementLocated(modal));
                return;
            } catch (TimeoutException notOpenedYet) {
                System.out.println("Doctor dialog did not open (attempt " + attempt + "), retrying.");
            }
        }

        throw new AssertionError("Could not open the profile dialog for " + doctorName);
    }

    private static void pause(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        }
    }

    /** Same default date the UI uses when the doctor dialog opens (tomorrow, UTC). */
    private static LocalDate dialogDefaultDate() {
        return LocalDate.now(ZoneOffset.UTC).plusDays(1);
    }

    /**
     * Returns the doctor with free slots on the earliest date, starting from the
     * dialog's default date, so the dialog normally opens straight onto free slots.
     */
    private DoctorWithSlots findDoctorWithSlotsViaApi() {

        try {
            HttpClient client = HttpClient.newBuilder()
                    .version(HttpClient.Version.HTTP_1_1)
                    .connectTimeout(Duration.ofSeconds(5)).build();

            String apiBase = detectApiBase();

            System.out.println("Reading availability from " + apiBase);

            JsonNode doctors = getJson(client, apiBase + "/doctors");

            for (int dayOffset = 0; dayOffset < 14; dayOffset++) {

                LocalDate date = dialogDefaultDate().plusDays(dayOffset);

                for (JsonNode doctor : doctors) {

                    JsonNode slots = getJson(client, apiBase + "/doctors/"
                            + doctor.get("id").asLong() + "/availability?date=" + date);

                    if (slots.isArray() && !slots.isEmpty()) {
                        return new DoctorWithSlots(doctor.get("name").asText(), date);
                    }
                }
            }

        } catch (Exception exception) {
            throw new AssertionError("Could not read doctor availability from the API.", exception);
        }

        throw new AssertionError(
                "No doctor has an available appointment slot within the next 14 days.");
    }

    /**
     * The UI may call the API through the Vite proxy (/api) or directly
     * (VITE_API_URL), so read the base URL from the page's own doctor request.
     * Override with -Dmedibook.apiUrl=http://host:port/api if needed.
     */
    private String detectApiBase() {

        String configured = System.getProperty("medibook.apiUrl");

        if (configured != null && !configured.isBlank()) {
            return configured.replaceAll("/+$", "");
        }

        Object detected = ((JavascriptExecutor) driver).executeScript(
                "const entry = performance.getEntriesByType('resource')"
                        + ".map(e => e.name.split('?')[0]).find(n => n.endsWith('/doctors'));"
                        + "return entry ? entry.slice(0, -'/doctors'.length) : null;");

        return detected != null ? detected.toString() : BASE_URL + "/api";
    }

    private static JsonNode getJson(HttpClient client, String url) throws Exception {

        HttpResponse<String> response = client.send(
                HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(10)).GET().build(),
                HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() != 200) {
            throw new IllegalStateException("GET " + url + " returned " + response.statusCode());
        }

        return JSON.readTree(response.body());
    }

    // CHANGE APPOINTMENT DATE

    private void changeAppointmentDate(LocalDate date) {

        WebElement dateInput = wait.until(ExpectedConditions.visibilityOfElementLocated(DATE_INPUT));

        ((JavascriptExecutor) driver).executeScript(
                "const input = arguments[0];"
                        + "const setter = Object.getOwnPropertyDescriptor("
                        + "HTMLInputElement.prototype, 'value').set;"
                        + "setter.call(input, arguments[1]);"
                        + "input.dispatchEvent(new Event('input', { bubbles: true }));"
                        + "input.dispatchEvent(new Event('change', { bubbles: true }));",
                dateInput,
                date.toString());
    }
}
