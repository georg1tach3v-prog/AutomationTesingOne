import io.github.bonigarcia.wdm.WebDriverManager;
import org.openqa.selenium.*;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.annotations.*;
import org.openqa.selenium.chrome.ChromeOptions;
import java.time.Duration;
import java.util.List;

/**
 * P1/P2: Cart Integrity and Calculation Regression Suite
 * This suite verifies the core shopping cart functionality: adding products, 
 * updating quantities, removing items, and ensuring price calculations are accurate.
 */
public class CartIntegrityTest {

    private WebDriver driver;
    private WebDriverWait wait;

    // --- Configuration, Setup, and Teardown ---

    @BeforeMethod
    public void beforeMethod() {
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
    }

    @AfterMethod
    public void afterMethod() {
        if (driver != null) {
            driver.quit();
        }
    }

    // --- Test Data and Constants ---
    private static final String BASE_URL = "https://automationexercise.com/";
    private static final String EMPTY_CART_MESSAGE = "Cart is empty!"; // Based on site's likely behavior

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

    // --- Helper Method for Quick Setup ---

    /**
     * Finds and clicks the 'Add to cart' button for the first visible product.
     * Clicks 'View Cart' in the confirmation modal.
     */
    private void addFirstProductAndNavigateToCart() {
        // Go to Products Page to ensure we have products to click
        driver.get(BASE_URL + "/products");
        wait.until(ExpectedConditions.urlContains("/products"));

        // Use JS to scroll down if necessary and click the first product's 'Add to cart' overlay button
        WebElement firstProductOverlay = wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.xpath("(//div[@class='productinfo text-center']/a[contains(text(), 'Add to cart')])[1]")
        ));

        // Use JavaScriptExecutor to click hidden/overlay elements reliably
        ((JavascriptExecutor) driver).executeScript("arguments[0].click();", firstProductOverlay);

        // Wait for the modal and click 'View Cart'
        By viewCartButton = By.cssSelector(".modal-content a[href='/view_cart']");
        wait.until(ExpectedConditions.visibilityOfElementLocated(viewCartButton)).click();

        // Verify we are on the cart page
        wait.until(ExpectedConditions.urlContains("/view_cart"));
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("cart_info")));
    }


    // --- Page Object Model (POM) Inner Class ---

    /**
     * Encapsulates the Shopping Cart Page functionality and validation.
     */
    public class CartPage {
        // Locators for the cart table structure
        private final By cartTable = By.id("cart_info_table");
        private final By firstProductRow = By.xpath("//tbody/tr[1]");
        private final By firstProductRemoveButton = By.cssSelector(".cart_delete a");
        private final By firstProductQuantityInput = By.cssSelector("td.cart_quantity input");
        private final By emptyCartText = By.xpath("//section[@id='cart_items']//b");

        // Cell locators relative to a product row
        private final By unitPriceCell = By.cssSelector("td.cart_price p");
        private final By quantityCell = By.cssSelector("td.cart_quantity input");
        private final By totalPriceCell = By.cssSelector("td.cart_total p");

        public void navigateToHomePage() {
            driver.get(BASE_URL);
            handleAdBlockersAndOverlays();
            handleConsentPopup();
        }

        /**
         * Parses the price string (e.g., "Rs. 500") and returns the numerical value.
         */
        private double parsePrice(String priceText) {
            // Remove currency symbol and whitespace, then parse
            return Double.parseDouble(priceText.replaceAll("[^0-9.]", "").trim());
        }

        /**
         * Verifies the unit price, quantity, and total price calculation for the first row.
         * Returns the unit price for external use in other calculation tests.
         */
        public double verifyCartItemIntegrity(int expectedQuantity) {
            WebElement row = wait.until(ExpectedConditions.visibilityOfElementLocated(firstProductRow));

            // Extract values
            double unitPrice = parsePrice(row.findElement(unitPriceCell).getText());
            int actualQuantity = Integer.parseInt(row.findElement(quantityCell).getAttribute("value"));
            double actualTotalPrice = parsePrice(row.findElement(totalPriceCell).getText());

            // 1. Verify Quantity
            Assert.assertEquals(actualQuantity, expectedQuantity, "Quantity mismatch in cart.");

            // 2. Verify Price Calculation (MT-46)
            double expectedTotalPrice = unitPrice * expectedQuantity;

            // Use a delta of 0.01 for floating point comparison robustness
            Assert.assertEquals(actualTotalPrice, expectedTotalPrice, 0.01,
                    String.format("Calculation Error: %s x %d != %s (Expected: %s)",
                            unitPrice, expectedQuantity, actualTotalPrice, expectedTotalPrice));

            System.out.printf("INFO: Cart calculation verified: %.2f x %d = %.2f%n",
                    unitPrice, expectedQuantity, actualTotalPrice);

            return unitPrice;
        }

        public void removeFirstItem() {
            wait.until(ExpectedConditions.elementToBeClickable(firstProductRemoveButton)).click();
        }

        public void verifyCartIsEmpty() {
            // Check for the "Cart is empty!" message or similar text
            String emptyText = wait.until(ExpectedConditions.visibilityOfElementLocated(emptyCartText)).getText();
            Assert.assertTrue(emptyText.contains("empty"), "Cart is not empty after item removal.");
        }

        public void updateFirstItemQuantity(int newQuantity) {
            WebElement quantityInput = wait.until(ExpectedConditions.visibilityOfElementLocated(firstProductQuantityInput));

            // Clear the existing value and send the new quantity
            quantityInput.clear();
            quantityInput.sendKeys(String.valueOf(newQuantity));

            // To trigger the update, we press ENTER or click away (pressing ENTER is more reliable)
            quantityInput.sendKeys(Keys.ENTER);

            // Wait for the cart to re-render or the quantity input to stabilize
            // The site may implicitly update the price without a page refresh
            wait.until(ExpectedConditions.attributeToBe(quantityInput, "value", String.valueOf(newQuantity)));
        }
    }

    // --- The Cart Integrity Test Methods ---

    @Test(description = "P1: Cart Integrity - Add single item and verify price calculation (MT-46)")
    public void testAddSingleItemAndVerifyCalculation() {
        CartPage cartPage = new CartPage();
        cartPage.navigateToHomePage();

        // 1. Setup: Add one product and navigate to the cart
        addFirstProductAndNavigateToCart();

        // 2. Verification: Check integrity for quantity 1
        cartPage.verifyCartItemIntegrity(1);
        System.out.println("TEST SUCCESS: Single item added and price calculation verified.");
    }

    @Test(description = "P1: Cart Integrity - Verify item removal functionality (MT-41)")
    public void testItemRemovalFromCart() {
        CartPage cartPage = new CartPage();
        cartPage.navigateToHomePage();

        // 1. Setup: Add a product
        addFirstProductAndNavigateToCart();

        // 2. Action: Remove the item
        cartPage.removeFirstItem();

        // 3. Verification: Check that the cart is now empty
        cartPage.verifyCartIsEmpty();
        System.out.println("TEST SUCCESS: Item successfully removed and cart verified as empty.");
    }

    @Test(description = "P1: Cart Integrity - Update product quantity and verify new total (MT-24/MT-46)")
    public void testUpdateQuantityAndRecalculate() {
        CartPage cartPage = new CartPage();
        cartPage.navigateToHomePage();

        // 1. Setup: Add one product and navigate to the cart
        addFirstProductAndNavigateToCart();

        final int NEW_QUANTITY = 5;

        // 2. Action: Update quantity in the cart table
        cartPage.updateFirstItemQuantity(NEW_QUANTITY);

        // 3. Verification: Check that the quantity is updated AND the total price is recalculated
        cartPage.verifyCartItemIntegrity(NEW_QUANTITY);
        System.out.println("TEST SUCCESS: Quantity updated to " + NEW_QUANTITY + " and total price recalculated correctly.");
    }
}