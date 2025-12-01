import io.github.bonigarcia.wdm.WebDriverManager;
import org.openqa.selenium.*;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.annotations.*;
import com.github.javafaker.Faker;
import org.openqa.selenium.chrome.ChromeOptions;
import java.time.Duration;

/**
 * P1/P2: Registration Validation Suite
 * This suite focuses on the integrity and validation of the user registration process,
 * covering both the happy path and critical negative scenarios like duplicate emails.
 * It uses the Page Object Model (POM) and TestNG.
 */
public class RegistrationValidationTest {

    private WebDriver driver;
    private WebDriverWait wait;
    private Faker faker = new Faker();
    private String userEmail;
    private String userName;

    // --- Configuration, Setup, and Teardown ---

    @BeforeMethod
    public void beforeMethod() {
        // Initialize WebDriver and create new, unique test data
        WebDriverManager.chromedriver().setup();
        driver = new ChromeDriver();
        driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(10));
        wait = new WebDriverWait(driver, Duration.ofSeconds(15));
        driver.manage().window().maximize();

        // --- START: Configuration to Disable Notifications ---
        ChromeOptions options = new ChromeOptions();

        // Add the argument to block the permission request pop-up for notifications.
        // This is the standard way to handle notifications in Selenium.
        options.addArguments("--disable-notifications");

        // --- END: Configuration to Disable Notifications ---

        userName = faker.name().firstName();
        userEmail = faker.internet().emailAddress();

            }

    @AfterMethod
    public void afterMethod() {
        if (driver != null) {
            driver.quit();
        }
    }

    // --- Test Data and Constants ---
    private static final String BASE_URL = "https://automationexercise.com/";
    private static final String VALID_PASSWORD = "ValidPassword123";
    private static final String ERROR_DUPLICATE_EMAIL = "Email Address already exist!";
    private static final By SIGNUP_LOGIN_LINK = By.cssSelector("a[href='/login']");

    // --- Pop-up/Interstitial Handlers (for stability) ---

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
            // Log for debugging but don't fail the test
            System.err.println("WARNING: Could not execute JS for overlay handling.");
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
                System.out.println("INFO: Consent modal handled.");
            }
        } catch (Exception e) {
            System.out.println("INFO: No consent modal appeared, continuing test.");
        }
    }

    // --- Page Object Model (POM) Inner Classes for Abstraction ---

    public class HomePage {
        public void navigateAndHandlePopups() {
            driver.get(BASE_URL);
            Assert.assertEquals(driver.getTitle(), "Automation Exercise", "Home page title mismatch.");

            handleAdBlockersAndOverlays();
            handleConsentPopup();
        }

        public void clickSignupLogin() {
            driver.findElement(SIGNUP_LOGIN_LINK).click();
        }
    }

    /**
     * Represents the Signup/Registration flows.
     */
    public class RegisterPage {
        private final By newUserSignupName = By.cssSelector("input[data-qa='signup-name']");
        private final By newUserSignupEmail = By.cssSelector("input[data-qa='signup-email']");
        private final By signupButton = By.cssSelector("button[data-qa='signup-button']");
        private final By duplicateEmailError = By.xpath("//form[@action='/signup']//p[contains(text(), '" + ERROR_DUPLICATE_EMAIL + "')]");
        private final By accountCreatedHeader = By.cssSelector("h2[data-qa='account-created']");
        private final By continueButton = By.cssSelector("a[data-qa='continue-button']");
        private final By deleteAccountLink = By.cssSelector("a[href='/delete_account']");

        // Account Information Locators (a subset used for form submission)
        private final By passwordField = By.id("password");
        private final By firstNameField = By.id("first_name");
        private final By lastNameField = By.id("last_name");
        private final By address1Field = By.id("address1");
        private final By countryDropdown = By.id("country");
        private final By stateField = By.id("state");
        private final By cityField = By.id("city");
        private final By zipCodeField = By.id("zipcode");
        private final By mobileNumberField = By.id("mobile_number");
        private final By createAccountButton = By.cssSelector("button[data-qa='create-account']");


        /**
         * Fills the initial signup form and clicks the button.
         */
        public void startRegistration(String name, String email) {
            wait.until(ExpectedConditions.visibilityOfElementLocated(newUserSignupName)).sendKeys(name);
            driver.findElement(newUserSignupEmail).sendKeys(email);
            driver.findElement(signupButton).click();
        }

        /**
         * Fills all mandatory fields on the Account Information page.
         */
        public void fillFullAccountDetails(String password) {
            // Wait for the form to load
            wait.until(ExpectedConditions.visibilityOfElementLocated(passwordField));

            // Fill mandatory fields with valid data
            driver.findElement(By.id("id_gender1")).click();
            driver.findElement(passwordField).sendKeys(password);
            new Select(driver.findElement(By.id("days"))).selectByValue("1");
            new Select(driver.findElement(By.id("months"))).selectByValue("1");
            new Select(driver.findElement(By.id("years"))).selectByValue("2000");

            driver.findElement(firstNameField).sendKeys(faker.name().firstName());
            driver.findElement(lastNameField).sendKeys(faker.name().lastName());
            driver.findElement(address1Field).sendKeys(faker.address().streetAddress());
            new Select(driver.findElement(countryDropdown)).selectByValue("United States");
            driver.findElement(stateField).sendKeys(faker.address().state());
            driver.findElement(cityField).sendKeys(faker.address().city());
            driver.findElement(zipCodeField).sendKeys(faker.address().zipCode());
            driver.findElement(mobileNumberField).sendKeys(faker.phoneNumber().cellPhone());
        }

        public void clickCreateAccount() {
            driver.findElement(createAccountButton).click();
        }

        public boolean isAccountCreated() {
            try {
                return wait.until(ExpectedConditions.visibilityOfElementLocated(accountCreatedHeader)).isDisplayed();
            } catch (TimeoutException e) {
                return false;
            }
        }

        public String getDuplicateEmailError() {
            return wait.until(ExpectedConditions.visibilityOfElementLocated(duplicateEmailError)).getText();
        }

        public void clickContinueAndDeleteAccount() {
            driver.findElement(continueButton).click();
            // Assuming this is a one-time test, we clean up the created account
            wait.until(ExpectedConditions.elementToBeClickable(deleteAccountLink)).click();
            wait.until(ExpectedConditions.urlContains("/delete_account"));
            System.out.println("INFO: Account deleted for cleanup.");
        }
    }

    // --- The Registration Validation Test Methods ---

    @Test(description = "P1: Registration - Verify successful registration (Happy Path)")
    public void testSuccessfulRegistration() {
        HomePage homePage = new HomePage();
        RegisterPage registerPage = new RegisterPage();

        // 1. Navigate and start signup
        homePage.navigateAndHandlePopups();
        homePage.clickSignupLogin();

        // 2. Start registration with unique data
        registerPage.startRegistration(userName, userEmail);

        // 3. Fill and submit all mandatory fields
        registerPage.fillFullAccountDetails(VALID_PASSWORD);
        registerPage.clickCreateAccount();

        // 4. Verification
        Assert.assertTrue(registerPage.isAccountCreated(), "Account creation failed for valid data.");

        // 5. Cleanup
        registerPage.clickContinueAndDeleteAccount();
    }

    @Test(description = "P2: Registration - Verify error when using an already registered email")
    public void testRegistrationWithExistingEmail() {
        HomePage homePage = new HomePage();
        RegisterPage registerPage = new RegisterPage();

        // 1. Setup: Register a user first to guarantee an existing email
        homePage.navigateAndHandlePopups();
        homePage.clickSignupLogin();

        registerPage.startRegistration("TempUser", "existing@example.com");
        registerPage.fillFullAccountDetails(VALID_PASSWORD);
        registerPage.clickCreateAccount();
        Assert.assertTrue(registerPage.isAccountCreated(), "Setup failed: Initial account creation failed.");
        registerPage.clickContinueAndDeleteAccount();

        // 2. Navigate back to signup page
        homePage.navigateAndHandlePopups();
        homePage.clickSignupLogin();

        // 3. Attempt to register again with the same email
        registerPage.startRegistration("DuplicateUser", "existing@example.com");

        // 4. Verification
        String actualError = registerPage.getDuplicateEmailError();
        Assert.assertEquals(actualError, ERROR_DUPLICATE_EMAIL, "Incorrect error message for duplicate email.");
        System.out.println("TEST SUCCESS: Correctly validated duplicate email error.");
    }

    @Test(description = "P2: Registration - Verify error when submitting initial form with empty mandatory fields")
    public void testRegistrationWithEmptyFields() {
        HomePage homePage = new HomePage();

        // 1. Navigate and go to signup section
        homePage.navigateAndHandlePopups();
        homePage.clickSignupLogin();

        // 2. Attempt to click Signup button with empty Name and Email fields
        WebElement signupButton = driver.findElement(By.cssSelector("button[data-qa='signup-button']"));
        signupButton.click();

        // 3. Verification: Check for HTML5 'required' validation/browser pop-up preventing submission.
        // Since Selenium cannot directly read the browser's native HTML5 validation message, 
        // we assert that we STAY on the same page and no new elements (like the Account Info form) load.

        // Check for presence of the 'New User Signup!' header which confirms we are still on the login page
        WebElement signupHeader = wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.xpath("//h2[text()='New User Signup!']")));

        Assert.assertTrue(signupHeader.isDisplayed(), "Signup form submission should have been blocked by HTML5 validation, but it appears to have proceeded.");

        // Assert that the next page element (password field) is NOT visible
        boolean passwordFieldVisible = false;
        try {
            driver.findElement(By.id("password")).isDisplayed();
            passwordFieldVisible = true;
        } catch (NoSuchElementException e) {
            // Expected: Element is not found, meaning we are still on the initial signup form.
        }
        Assert.assertFalse(passwordFieldVisible, "The form submitted successfully without required fields. Validation failed.");
        System.out.println("TEST SUCCESS: Initial signup form correctly blocked empty submission.");
    }
}