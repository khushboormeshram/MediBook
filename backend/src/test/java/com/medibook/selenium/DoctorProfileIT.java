package com.medibook.selenium;

import java.net.HttpURLConnection;
import java.net.URL;
import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import org.openqa.selenium.By;
import org.openqa.selenium.ElementClickInterceptedException;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Logs in as each seeded demo doctor and, without any manual clicks,
 * opens "Professional profile" and "Manage availability" from the dashboard
 * and verifies the seeded profile details and weekly schedule.
 */
class DoctorProfileIT {

    private static final String BASE_URL = System.getProperty("medibook.baseUrl", "http://localhost:5173");
    private static final String DOCTOR_PASSWORD = "Doctor@123";

    private static final By LOGIN_BUTTON = By.xpath("//header//button[normalize-space()='Log in']");
    private static final By AUTH_MODAL = By.cssSelector(".auth-modal");
    private static final By EMAIL_INPUT = By.cssSelector(".auth-modal input[name='email']");
    private static final By PASSWORD_INPUT = By.cssSelector(".auth-modal input[name='password']");
    private static final By SUBMIT_BUTTON = By.cssSelector(".auth-modal form .auth-submit");

    private static final By SIDEBAR = By.cssSelector("aside.dash-sidebar");
    private static final By PROFESSIONAL_PROFILE_LINK =
            By.xpath("//aside[contains(@class,'dash-sidebar')]//button[normalize-space()='Professional profile']");
    private static final By MANAGE_AVAILABILITY_LINK =
            By.xpath("//aside[contains(@class,'dash-sidebar')]//button[normalize-space()='Manage availability']");

    private static final By PROFILE_MODAL = By.cssSelector(".admin-create-modal");
    private static final By PROFILE_MODAL_CLOSE = By.cssSelector(".admin-create-modal button[aria-label='Close']");
    private static final By SCHEDULE_MODAL = By.cssSelector(".schedule-modal");
    private static final By SCHEDULE_ROWS = By.cssSelector(".schedule-modal .schedule-row");
    private static final By SCHEDULE_MODAL_CLOSE = By.cssSelector(".schedule-modal button[aria-label='Close']");

    private static WebDriver driver;
    private static WebDriverWait wait;

    @BeforeAll
    static void startBrowser() throws InterruptedException {
        waitForApplication();
        ChromeOptions options = new ChromeOptions();
        options.addArguments("--window-size=1440,1100", "--disable-gpu");
        if (Boolean.getBoolean("medibook.headless")) {
            options.addArguments("--headless=new");
        }
        driver = new ChromeDriver(options);
        wait = new WebDriverWait(driver, Duration.ofSeconds(30));
        wait.pollingEvery(Duration.ofMillis(200));
    }

    @AfterAll
    static void closeBrowser() {
        if (driver != null) {
            driver.quit();
        }
    }

    @BeforeEach
    void openCleanApplication() {
        driver.get(BASE_URL);
        js("window.localStorage.clear(); window.sessionStorage.clear();");
        driver.navigate().refresh();
        wait.until(ExpectedConditions.elementToBeClickable(LOGIN_BUTTON));
    }

    @ParameterizedTest(name = "{1} can view profile and availability")
    @CsvSource(delimiter = '|', value = {
            "dr.ananya@medibook.local | Dr. Ananya Rao      | Orthopedics | Pune      | MONDAY,WEDNESDAY,FRIDAY",
            "dr.rohan@medibook.local  | Dr. Rohan Kulkarni  | Neurology   | Mumbai    | TUESDAY,THURSDAY,SATURDAY",
            "dr.priya@medibook.local  | Dr. Priya Nair      | Pediatrics  | Bengaluru | MONDAY,TUESDAY,THURSDAY,SATURDAY",
            "dr.vikram@medibook.local | Dr. Vikram Singh    | ENT         | Delhi     | MONDAY,WEDNESDAY,FRIDAY",
            "dr.sneha@medibook.local  | Dr. Sneha Deshpande | Gynecology  | Nagpur    | TUESDAY,WEDNESDAY,FRIDAY,SATURDAY"
    })
    void doctorCanViewProfileAndAvailabilityAfterLogin(String email, String name, String specialty,
                                                       String location, String days) {
        logInAsDoctor(email);

        // Doctors land on the dashboard; open the profile automatically.
        wait.until(d -> d.getCurrentUrl().endsWith("/dashboard"));
        wait.until(ExpectedConditions.visibilityOfElementLocated(SIDEBAR));
        waitForToastsToClear();

        robustClick(PROFESSIONAL_PROFILE_LINK);
        WebElement profileModal = wait.until(ExpectedConditions.visibilityOfElementLocated(PROFILE_MODAL));
        assertTrue(profileModal.getText().contains("YOUR PROFESSIONAL DETAILS"),
                "Professional profile modal should be shown.");

        assertEquals(name, fieldValue("Display name"));
        assertEquals(specialty, fieldValue("Specialty"));
        assertEquals(location, fieldValue("Location"));

        robustClick(PROFILE_MODAL_CLOSE);
        wait.until(ExpectedConditions.invisibilityOfElementLocated(PROFILE_MODAL));

        // Open weekly availability and check the seeded working days.
        robustClick(MANAGE_AVAILABILITY_LINK);
        wait.until(ExpectedConditions.visibilityOfElementLocated(SCHEDULE_MODAL));
        wait.until(d -> !d.findElements(SCHEDULE_ROWS).isEmpty());

        List<String> expectedDays = java.util.Arrays.stream(days.split(",")).sorted().toList();
        List<String> actualDays = driver.findElements(SCHEDULE_ROWS).stream()
                .map(row -> new Select(row.findElement(By.cssSelector("select[aria-label='Day']")))
                        .getFirstSelectedOption().getAttribute("value"))
                .sorted()
                .toList();
        assertEquals(expectedDays, actualDays, "Seeded availability days should match.");

        robustClick(SCHEDULE_MODAL_CLOSE);
        wait.until(ExpectedConditions.invisibilityOfElementLocated(SCHEDULE_MODAL));
    }

    private void logInAsDoctor(String email) {
        robustClick(LOGIN_BUTTON);
        wait.until(ExpectedConditions.visibilityOfElementLocated(AUTH_MODAL));
        WebElement emailField = wait.until(ExpectedConditions.visibilityOfElementLocated(EMAIL_INPUT));
        emailField.clear();
        emailField.sendKeys(email);
        WebElement passwordField = driver.findElement(PASSWORD_INPUT);
        passwordField.clear();
        passwordField.sendKeys(DOCTOR_PASSWORD);
        robustClick(SUBMIT_BUTTON);
        wait.until(d -> Boolean.TRUE.equals(js(
                "return Boolean(localStorage.getItem('medibook_token') && localStorage.getItem('medibook_user'));")));
        wait.until(ExpectedConditions.invisibilityOfElementLocated(AUTH_MODAL));
    }

    private String fieldValue(String label) {
        By input = By.xpath("//div[contains(@class,'admin-create-modal')]//label[starts-with(normalize-space(),'"
                + label + "')]//*[self::input or self::textarea]");
        return wait.until(ExpectedConditions.visibilityOfElementLocated(input)).getDomProperty("value");
    }

    /** Clicks once the element is clickable, falling back to a JS click if a toast/overlay intercepts it. */
    private void robustClick(By locator) {
        WebElement element = wait.until(ExpectedConditions.elementToBeClickable(locator));
        js("arguments[0].scrollIntoView({block:'center'});", element);
        try {
            element.click();
        } catch (ElementClickInterceptedException e) {
            js("arguments[0].click();", element);
        }
    }

    private void waitForToastsToClear() {
        try {
            new WebDriverWait(driver, Duration.ofSeconds(8))
                    .until(ExpectedConditions.invisibilityOfElementLocated(By.cssSelector(".toast")));
        } catch (org.openqa.selenium.TimeoutException ignored) {
            // A lingering toast is handled by the JS-click fallback.
        }
    }

    private static Object js(String script, Object... args) {
        return ((JavascriptExecutor) driver).executeScript(script, args);
    }

    private static void waitForApplication() throws InterruptedException {
        long end = System.currentTimeMillis() + 45000;
        while (System.currentTimeMillis() < end) {
            try {
                HttpURLConnection c = (HttpURLConnection) new URL(BASE_URL).openConnection();
                c.setConnectTimeout(2000);
                c.setReadTimeout(2000);
                int code = c.getResponseCode();
                c.disconnect();
                if (code >= 200 && code < 500) {
                    return;
                }
            } catch (Exception ignored) {
                // keep waiting
            }
            Thread.sleep(1000);
        }
        throw new AssertionError("Frontend is not reachable at " + BASE_URL);
    }
}
