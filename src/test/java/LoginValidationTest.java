import io.github.bonigarcia.wdm.WebDriverManager;
import org.openqa.selenium.*;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.openqa.selenium.support.ui.Select; // <-- Добавен липсващ импорт
import org.testng.Assert;
import org.testng.annotations.*;
import com.github.javafaker.Faker;

import java.time.Duration;

/**
 * P2: Login Validation Suite
 * This suite verifies the core login functionality, focusing on both the successful
 * login path and critical negative scenarios (invalid credentials, locked accounts, etc.).
 * Since we cannot guarantee an unlocked test account, we focus on:
 * 1. Successful Registration and Login (As a baseline).
 * 2. Invalid Email/Password combination.
 */
public class LoginValidationTest {

    private WebDriver driver;
    private WebDriverWait wait;
    private Faker faker = new Faker();
    private String registeredEmail;
    private final String registeredPassword = "LoginPassword789";


    // --- Configuration, Setup, and Teardown ---

    @BeforeMethod
    public void beforeMethod() {
        WebDriverManager.chromedriver().setup();
        driver = new ChromeDriver();
        driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(10));
        wait = new WebDriverWait(driver, Duration.ofSeconds(15));
        driver.manage().window().maximize();

        // Generate unique test data for the successful login test
        registeredEmail = faker.internet().emailAddress();
    }

    @AfterMethod
    public void afterMethod() {
        // Clean up: Attempt to delete the account created during the successful test
        try {
            if (driver != null) {
                // Assuming user is logged in after successful test
                driver.get(BASE_URL);
                handleAdBlockersAndOverlays();
                handleConsentPopup();

                // Click Delete Account link
                WebElement deleteLink = wait.until(ExpectedConditions.elementToBeClickable(
                        By.cssSelector("a[href='/delete_account']")
                ));
                deleteLink.click();

                // Confirm deletion
                wait.until(ExpectedConditions.urlContains("/delete_account"));
                driver.findElement(By.cssSelector("a[data-qa='continue-button']")).click();
                System.out.println("INFO: Account cleaned up successfully.");
            }
        } catch (Exception e) {
            System.out.println("INFO: No account cleanup needed or cleanup failed: " + e.getMessage());
        } finally {
            if (driver != null) {
                driver.quit();
            }
        }
    }

    // --- Test Data and Constants ---
    private static final String BASE_URL = "https://automationexercise.com/";
    private static final By SIGNUP_LOGIN_LINK = By.cssSelector("a[href='/login']");
    private static final By LOGGED_IN_AS_TEXT = By.cssSelector("li a b");
    private static final String INVALID_LOGIN_MESSAGE = "Your email or password is incorrect!";

    // --- Pop-up/Interstitial Handlers (copied for stability) ---
    private void handleAdBlockersAndOverlays() {
        String script =
                "var ads = document.querySelectorAll('.adsbygoogle, #at-cv-lightbox-content, .fancybox-overlay, .pushy-scrolling-container');" +
                        "ads.forEach(function(ad) { ad.style.display = 'none'; });" +
                        "var iframe = document.getElementById('ad-iframe'); if(iframe) iframe.style.display = 'none';" +
                        "var fixedElements = document.querySelectorAll('[style*=\"position: fixed\"], [style*=\"position: sticky\"]');" +
                        "fixedElements.forEach(function(el) { if(el.offsetHeight > 100) el.style.display = 'none'; });";
        try {
            ((JavascriptExecutor) driver).executeScript(script);
        } catch (WebDriverException e) {
        }
    }

    public void handleConsentPopup() {
        try {
            WebDriverWait shortWait = new WebDriverWait(driver, Duration.ofSeconds(3));
            WebElement consentButton = shortWait.until(ExpectedConditions.elementToBeClickable(
                    By.xpath("//button[contains(@class, 'consent') or contains(translate(text(), 'abcdefghijklmnopqrstuvwxyz', 'ABCDEFGHIJKLMNOPQRSTUVWXYZ'), 'CONSENT') or contains(translate(text(), 'abcdefghijklmnopqrstuvwxyz', 'ABCDEFGHIJKLMNOPQRSTUVWXYZ'), 'AGREE')]")
            ));
            if (consentButton.isDisplayed()) {
                consentButton.click();
            }
        } catch (Exception e) {
        }
    }

    // --- Page Object Model (POM) Inner Class ---

    /**
     * Encapsulates the Login/Signup and Home Page actions.
     */
    public class LoginPage {
        // Login Locators
        private final By loginEmailField = By.cssSelector("input[data-qa='login-email']");
        private final By loginPasswordField = By.cssSelector("input[data-qa='login-password']");
        private final By loginButton = By.cssSelector("button[data-qa='login-button']");
        private final By invalidLoginError = By.xpath("//form[@action='/login']//p[contains(text(), '" + INVALID_LOGIN_MESSAGE + "')]");

        // Signup Locators (for test setup)
        private final By newUserSignupName = By.cssSelector("input[data-qa='signup-name']");
        private final By newUserSignupEmail = By.cssSelector("input[data-qa='signup-email']");
        private final By signupButton = By.cssSelector("button[data-qa='signup-button']");
        private final By accountCreatedHeader = By.cssSelector("h2[data-qa='account-created']");
        private final By continueButton = By.cssSelector("a[data-qa='continue-button']");


        public void navigateToLoginPage() {
            driver.get(BASE_URL);
            handleAdBlockersAndOverlays();
            handleConsentPopup();
            driver.findElement(SIGNUP_LOGIN_LINK).click();
            wait.until(ExpectedConditions.urlContains("/login"));
        }

        /**
         * Performs a full registration flow (simplified for test setup)
         */
        public void setupRegistration(String email, String password) {
            String name = faker.name().firstName();
            // Start signup
            driver.findElement(newUserSignupName).sendKeys(name);
            driver.findElement(newUserSignupEmail).sendKeys(email);
            driver.findElement(signupButton).click();

            // Fill account details (Simplified, only mandatory fields for login)
            wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("password"))).sendKeys(password);
            driver.findElement(By.id("id_gender1")).click();
            driver.findElement(By.id("first_name")).sendKeys(name);
            driver.findElement(By.id("last_name")).sendKeys(faker.name().lastName());
            driver.findElement(By.id("address1")).sendKeys(faker.address().streetAddress());
            driver.findElement(By.id("mobile_number")).sendKeys(faker.phoneNumber().cellPhone());
            new Select(driver.findElement(By.id("country"))).selectByValue("India");

            driver.findElement(By.cssSelector("button[data-qa='create-account']")).click();

            // Wait for account created and continue to Home Page
            wait.until(ExpectedConditions.visibilityOfElementLocated(accountCreatedHeader));
            driver.findElement(continueButton).click();
            wait.until(ExpectedConditions.urlToBe(BASE_URL + "/"));
            System.out.println("SETUP: Successfully created test user: " + email);
        }

        public void attemptLogin(String email, String password) {
            // Ensure on login page
            if (!driver.getCurrentUrl().endsWith("/login")) {
                navigateToLoginPage();
            }

            wait.until(ExpectedConditions.visibilityOfElementLocated(loginEmailField)).sendKeys(email);
            driver.findElement(loginPasswordField).sendKeys(password);
            driver.findElement(loginButton).click();
        }

        public boolean isLoggedIn() {
            try {
                // Check for 'Logged in as' link on the home page
                return wait.until(ExpectedConditions.visibilityOfElementLocated(LOGGED_IN_AS_TEXT)).isDisplayed();
            } catch (TimeoutException | NoSuchElementException e) {
                return false;
            }
        }

        public String getInvalidLoginError() {
            return wait.until(ExpectedConditions.visibilityOfElementLocated(invalidLoginError)).getText();
        }
    }

    // --- The Login Validation Test Methods ---

    @Test(description = "P1: Login - Successful login with valid credentials (Baseline)")
    public void testSuccessfulLogin() {
        LoginPage loginPage = new LoginPage();

        // 1. Setup: Create the test user
        loginPage.navigateToLoginPage();
        loginPage.setupRegistration(registeredEmail, registeredPassword);

        // 2. Action: Logout (if needed, though setup puts us on homepage logged in)
        // Explicitly logging out to test the login form itself
        driver.findElement(By.cssSelector("a[href='/logout']")).click();
        loginPage.navigateToLoginPage();

        // 3. Action: Attempt login
        loginPage.attemptLogin(registeredEmail, registeredPassword);

        // 4. Verification
        Assert.assertTrue(loginPage.isLoggedIn(), "Login failed with valid credentials.");
        System.out.println("TEST SUCCESS: Successfully logged in with valid credentials.");
    }

    @Test(description = "P2: Login - Verify error message for invalid credentials")
    public void testInvalidCredentialsLogin() {
        LoginPage loginPage = new LoginPage();
        loginPage.navigateToLoginPage();

        // 1. Action: Attempt login with random, non-existent credentials
        loginPage.attemptLogin("nonexistent" + faker.number().randomNumber() + "@test.com", "WrongPassword123");

        // 2. Verification: Check for the error message
        String actualError = loginPage.getInvalidLoginError();
        Assert.assertEquals(actualError, INVALID_LOGIN_MESSAGE, "Incorrect or missing error message for invalid login.");

        // 3. Verification: Ensure user is NOT logged in
        Assert.assertFalse(loginPage.isLoggedIn(), "User was incorrectly logged in with invalid credentials.");
        System.out.println("TEST SUCCESS: Invalid login attempt correctly blocked with error message.");
    }

    @Test(description = "P2: Login - Verify empty field submission is blocked by browser/HTML5 validation")
    public void testEmptyFieldLogin() {
        LoginPage loginPage = new LoginPage();
        loginPage.navigateToLoginPage();

        // 1. Action: Click login button with empty fields
        WebElement loginButton = driver.findElement(By.cssSelector("button[data-qa='login-button']"));
        loginButton.click();

        // 2. Verification: Assert that we remain on the login page (due to HTML5 'required')
        // Check for presence of the 'Login to your account' header
        WebElement loginHeader = wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.xpath("//h2[text()='Login to your account']")
        ));

        Assert.assertTrue(loginHeader.isDisplayed(), "Empty login submission should have been blocked, but form seems to have proceeded.");
        Assert.assertFalse(loginPage.isLoggedIn(), "User was incorrectly logged in with empty fields.");
        System.out.println("TEST SUCCESS: Empty login submission correctly blocked by front-end validation.");
    }
}