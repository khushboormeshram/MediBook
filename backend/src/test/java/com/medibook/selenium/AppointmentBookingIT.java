
package com.medibook.selenium;

import java.net.HttpURLConnection;
import java.net.URL;
import java.time.Duration;
import java.time.LocalDate;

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

    private String findDoctorWithAvailableSlotAndBook() {

        wait.until(ExpectedConditions.visibilityOfElementLocated(DOCTOR_CARDS));

        int doctorCount = driver.findElements(DOCTOR_CARDS).size();

        for (int doctorIndex = 0; doctorIndex < doctorCount; doctorIndex++) {

            WebElement doctorCard = driver.findElements(DOCTOR_CARDS).get(doctorIndex);

            String doctorName = doctorCard.findElement(By.cssSelector(".doctor-card-info h3")).getText();

            // Only the card's "View profile" button opens the doctor modal,
            // so click that button rather than the card itself.
            WebElement viewProfileButton = doctorCard.findElement(VIEW_PROFILE_BUTTON);

            ((JavascriptExecutor) driver).executeScript(
                    "arguments[0].scrollIntoView({block: 'center'});", viewProfileButton);

            wait.until(ExpectedConditions.elementToBeClickable(viewProfileButton));

            try {
                viewProfileButton.click();
            } catch (ElementClickInterceptedException exception) {
                // A toast can briefly overlap the button; click it via JavaScript.
                ((JavascriptExecutor) driver).executeScript("arguments[0].click();", viewProfileButton);
            }

            wait.until(ExpectedConditions.visibilityOfElementLocated(
                    By.cssSelector(".doctor-modal")));

            System.out.println("Opened profile of " + doctorName + " via View profile button.");

            for (int dayOffset = 0; dayOffset < 14; dayOffset++) {

                if (dayOffset > 0) {
                    changeAppointmentDate(
                            LocalDate.now().plusDays(dayOffset));
                }

                waitForAvailabilityResponse();

                var availableSlots = driver.findElements(SLOT_BUTTONS);

                if (!availableSlots.isEmpty()) {

                    WebElement firstAvailableSlot = availableSlots.get(0);

                    wait.until(ExpectedConditions.elementToBeClickable(
                            firstAvailableSlot));

                    firstAvailableSlot.click();

                    wait.until(ExpectedConditions.invisibilityOfElementLocated(
                            By.cssSelector(".doctor-modal")));

                    return doctorName;
                }
            }

            By closeButton = By.cssSelector(".doctor-modal button[aria-label='Close']");

            if (!driver.findElements(closeButton).isEmpty()) {

                driver.findElement(closeButton).click();

            } else {

                driver.navigate().refresh();

                wait.until(ExpectedConditions.visibilityOfElementLocated(
                        DOCTOR_CARDS));
            }
        }

        throw new AssertionError(
                "No available appointment slot was found for displayed doctors "
                        + "within the next 14 days.");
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

    // WAIT FOR APPOINTMENT AVAILABILITY RESPONSE

    private void waitForAvailabilityResponse() {

        wait.until(driver -> !driver.findElements(SLOT_BUTTONS).isEmpty()
                || !driver.findElements(
                        By.cssSelector(
                                ".doctor-modal .slots-empty:not([role='status'])"))
                        .isEmpty());
    }
}
