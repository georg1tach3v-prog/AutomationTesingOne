import io.github.bonigarcia.wdm.WebDriverManager;
import org.openqa.selenium.*;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.annotations.*;
import com.github.javafaker.Faker;

import java.time.Duration;

/**
 * P2: Guest Cart to User Checkout Persistence Test
 * This critical test verifies that items added to the shopping cart by an unauthenticated
 * user (Guest) are successfully preserved after the user registers and logs in.
 * This is a common requirement for e-commerce platforms.
 */
public class CartPersistenceTest {

    private WebDriver driver;
    private WebDriverWait wait;
    private Faker faker = new Faker();
    private String registeredEmail;
    private final String registeredPassword = "PersistencePassword123";
    private final String expectedProductName = "Blue Top"; // A known product name on the site
    private final int expectedQuantity = 1;


    // --- Configuration, Setup, and Teardown ---

    @BeforeMethod
    public void beforeMethod() {
        WebDriverManager.chromedriver().setup();
        driver = new ChromeDriver();
        driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(10));
        wait = new WebDriverWait(driver, Duration.ofSeconds(15));
        driver.manage().window().maximize();

        registeredEmail = faker.internet().emailAddress();
    }

    @AfterMethod
    public void afterMethod() {
        // Clean up the created test account (same cleanup logic as LoginValidationTest)
        try {
            if (driver != null) {
                driver.get(BASE_URL);
                handleAdBlockersAndOverlays();
                handleConsentPopup();

                WebElement deleteLink = wait.until(ExpectedConditions.elementToBeClickable(
                        By.cssSelector("a[href='/delete_account']")
                ));
                deleteLink.click();

                wait.until(ExpectedConditions.urlContains("/delete_account"));
                driver.findElement(By.cssSelector("a[data-qa='continue-button']")).click();
            }
        } catch (Exception e) {
            System.out.println("INFO: No persistence account cleanup needed or cleanup failed: " + e.getMessage());
        } finally {
            if (driver != null) {
                driver.quit();
            }
        }
    }

    // --- Test Data and Constants ---
    private static final String BASE_URL = "https://automationexercise.com/";
    private static final By SIGNUP_LOGIN_LINK = By.cssSelector("a[href='/login']");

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
     * Encapsulates the multi-step flow of this test.
     */
    public class PersistenceFlow {
        // Product Locators (Assuming we use the first product visible on the home page)
        private final By firstProductAddToCart = By.xpath("(//a[contains(@data-product-id, '') and text()='Add to cart'])[1]");
        private final By viewCartButtonModal = By.cssSelector(".modal-content a[href='/view_cart']");

        // Cart Locators
        private final By cartProductRow = By.xpath("//td[@class='cart_description']/h4/a");
        private final By cartQuantity = By.cssSelector("td.cart_quantity input");

        // Registration Locators (simplified)
        private final By newUserSignupName = By.cssSelector("input[data-qa='signup-name']");
        private final By newUserSignupEmail = By.cssSelector("input[data-qa='signup-email']");
        private final By signupButton = By.cssSelector("button[data-qa='signup-button']");
        private final By createAccountButton = By.cssSelector("button[data-qa='create-account']");
        private final By continueButton = By.cssSelector("a[data-qa='continue-button']");

        public void navigateToHomePage() {
            driver.get(BASE_URL);
            handleAdBlockersAndOverlays();
            handleConsentPopup();
        }

        public void addProductAsGuest() {
            // Find the first 'Add to Cart' button (e.g., for 'Blue Top')
            WebElement addToCartBtn = wait.until(ExpectedConditions.elementToBeClickable(firstProductAddToCart));
            addToCartBtn.click();

            // Click 'View Cart' to confirm item is added
            wait.until(ExpectedConditions.visibilityOfElementLocated(viewCartButtonModal)).click();
            wait.until(ExpectedConditions.urlContains("/view_cart"));
        }

        public void startRegistrationFromCart() {
            // Go back to the home page or click the link
            driver.findElement(By.cssSelector("a[href='/']")).click();
            wait.until(ExpectedConditions.elementToBeClickable(SIGNUP_LOGIN_LINK)).click();
        }

        /**
         * Performs a full registration flow and logs the user in.
         */
        public void completeRegistration(String email, String password) {
            String name = faker.name().firstName();

            // Start signup
            driver.findElement(newUserSignupName).sendKeys(name);
            driver.findElement(newUserSignupEmail).sendKeys(email);
            driver.findElement(signupButton).click();

            // Fill account details
            wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("password"))).sendKeys(password);
            driver.findElement(By.id("id_gender1")).click();
            driver.findElement(By.id("first_name")).sendKeys(name);
            driver.findElement(By.id("last_name")).sendKeys(faker.name().lastName());
            driver.findElement(By.id("address1")).sendKeys(faker.address().streetAddress());
            new org.openqa.selenium.support.ui.Select(driver.findElement(By.id("country"))).selectByValue("Canada");

            driver.findElement(By.cssSelector("button[data-qa='create-account']")).click();

            // Continue to Home Page
            wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector("h2[data-qa='account-created']")));
            driver.findElement(continueButton).click();
            wait.until(ExpectedConditions.urlToBe(BASE_URL + "/"));
        }

        public void navigateToCartAndVerifyPersistence(String productName, int quantity) {
            // Navigate back to the cart after login
            driver.findElement(By.cssSelector("a[href='/view_cart']")).click();
            wait.until(ExpectedConditions.urlContains("/view_cart"));

            // Verification 1: Check product name
            WebElement productLink = wait.until(ExpectedConditions.visibilityOfElementLocated(cartProductRow));
            Assert.assertEquals(productLink.getText().trim(), productName,
                    "Product name mismatch. Cart item was not preserved after login.");

            // Verification 2: Check product quantity
            String actualQuantity = driver.findElement(cartQuantity).getAttribute("value");
            Assert.assertEquals(Integer.parseInt(actualQuantity), quantity,
                    "Quantity mismatch. Cart quantity was not preserved after login.");
        }
    }

    // --- The Cart Persistence Test Method ---

    @Test(description = "P2: Cart Persistence - Verify guest cart items persist after registration and login")
    public void testGuestCartToUserCheckoutPersistence() {
        PersistenceFlow flow = new PersistenceFlow();

        // 1. Navigate and Add Product as GUEST
        flow.navigateToHomePage();
        flow.addProductAsGuest();

        // 2. Start Registration flow
        flow.startRegistrationFromCart();

        // 3. Complete Registration (This should log the user in)
        flow.completeRegistration(registeredEmail, registeredPassword);

        // 4. Verification: Navigate to the cart and check for the preserved item
        flow.navigateToCartAndVerifyPersistence(expectedProductName, expectedQuantity);

        System.out.println("TEST SUCCESS: Guest cart item persisted correctly after user registration and login.");
    }
}