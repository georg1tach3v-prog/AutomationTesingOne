import io.github.bonigarcia.wdm.WebDriverManager;
import org.openqa.selenium.*;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.annotations.*;

import java.time.Duration;
import java.util.List;

/**
 * P1/P2: Search Logic & Boundary Testing Suite
 * This suite verifies the core search functionality, including successful results, 
 * case insensitivity, and handling of various boundary conditions (empty, invalid).
 * It uses the Page Object Model (POM) and TestNG.
 */
public class SearchValidationTest {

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
    }

    @AfterMethod
    public void afterMethod() {
        if (driver != null) {
            driver.quit();
        }
    }

    // --- Test Data and Constants ---
    private static final String BASE_URL = "https://automationexercise.com/";
    private static final String SEARCH_RESULTS_TITLE = "Automation Exercise - Search Products";
    private static final String KNOWN_PRODUCT_KEYWORD = "Tshirt";
    private static final String INVALID_PRODUCT_KEYWORD = "XYZQWERTY";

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

    // --- Page Object Model (POM) Inner Class ---

    /**
     * Encapsulates the Search Bar and Search Results Page functionality.
     */
    public class SearchPage {
        private final By searchInput = By.id("search_product");
        private final By searchSubmitButton = By.id("submit_search");
        private final By searchResultsHeader = By.xpath("//h2[@class='title text-center' and text()='Searched Products']");
        private final By productItems = By.cssSelector(".single-products");
        private final By allProductsLink = By.cssSelector("a[href='/products']");


        public void navigateToHomePage() {
            driver.get(BASE_URL);
            Assert.assertEquals(driver.getTitle(), "Automation Exercise", "Home page title mismatch.");
            handleAdBlockersAndOverlays();
            handleConsentPopup();
        }

        public void searchForProduct(String searchTerm) {
            // Find the search input, ensure it is clear, then enter the term
            WebElement inputField = wait.until(ExpectedConditions.visibilityOfElementLocated(searchInput));

            inputField.clear();
            inputField.sendKeys(searchTerm);

            // Click the search button
            driver.findElement(searchSubmitButton).click();

            // Wait for the results header to confirm navigation
            wait.until(ExpectedConditions.urlContains("/products"));
            wait.until(ExpectedConditions.visibilityOfElementLocated(searchResultsHeader));
        }

        public int getResultCount() {
            // Return the count of product items found
            return driver.findElements(productItems).size();
        }

        public boolean isNoResultsDisplayed() {
            // A more realistic check: If no products are found, the count should be zero.
            return getResultCount() == 0;
        }

        public void navigateToProductsPage() {
            By productsLink = By.cssSelector("a[href='/products']");
            driver.findElement(productsLink).click();

            wait.until(ExpectedConditions.urlContains("/products"));
            wait.until(ExpectedConditions.titleContains("Products"));
            handleAdBlockersAndOverlays();
        }
    }

    // --- The Search Validation Test Methods ---

    @Test(description = "P1: Search - Verify successful search for a known product (MT-23)")
    public void testSuccessfulSearch() {
        SearchPage searchPage = new SearchPage();
        searchPage.navigateToHomePage();

        searchPage.navigateToProductsPage();

        // Perform search
        searchPage.searchForProduct(KNOWN_PRODUCT_KEYWORD);

        // Verification (Check if at least one result is displayed)
        int resultCount = searchPage.getResultCount();
        Assert.assertTrue(resultCount > 0, "Search for '" + KNOWN_PRODUCT_KEYWORD + "' returned zero results.");
        System.out.println("TEST SUCCESS: Found " + resultCount + " results for '" + KNOWN_PRODUCT_KEYWORD + "'.");
    }

    @Test(description = "P2: Search - Verify case insensitivity (MT-30)")
    public void testCaseInsensitiveSearch() {
        SearchPage searchPage = new SearchPage();
        searchPage.navigateToHomePage();

        // 1. Search with all lowercase
        searchPage.searchForProduct(KNOWN_PRODUCT_KEYWORD.toLowerCase());
        int lowerCaseCount = searchPage.getResultCount();
        Assert.assertTrue(lowerCaseCount > 0, "Lowercase search failed.");

        // Navigate back to clear search state
        searchPage.navigateToProductsPage();

        // 2. Search with all uppercase
        searchPage.searchForProduct(KNOWN_PRODUCT_KEYWORD.toUpperCase());
        int upperCaseCount = searchPage.getResultCount();
        Assert.assertTrue(upperCaseCount > 0, "Uppercase search failed.");

        // 3. Compare results (The total number of results should be the same)
        Assert.assertEquals(lowerCaseCount, upperCaseCount,
                "Case sensitivity issue: Result counts for lower and uppercase searches do not match.");
        System.out.println("TEST SUCCESS: Search is case insensitive (Result count: " + lowerCaseCount + ").");
    }

    @Test(description = "P2: Search - Verify zero results for an invalid keyword (MT-42)")
    public void testSearchForInvalidKeyword() {
        SearchPage searchPage = new SearchPage();
        searchPage.navigateToHomePage();

        // Perform search with an unlikely keyword
        searchPage.searchForProduct(INVALID_PRODUCT_KEYWORD);

        // Verification (Check that zero product items are displayed)
        int resultCount = searchPage.getResultCount();
        Assert.assertTrue(resultCount == 0,
                "Search for invalid keyword '" + INVALID_PRODUCT_KEYWORD + "' returned unexpected results: " + resultCount);
        System.out.println("TEST SUCCESS: Correctly returned zero results for invalid keyword.");
    }

    @Test(description = "P2: Search - Verify handling of empty string and whitespace (MT-32, MT-65)")
    public void testBoundarySearchInputs() {
        SearchPage searchPage = new SearchPage();
        searchPage.navigateToHomePage();

        // Test 1: Empty string search
        searchPage.searchForProduct("");
        // After an empty search, the site often redirects to the full products page
        Assert.assertTrue(driver.getCurrentUrl().contains("/products"), "Empty search did not redirect to the products page.");

        // Test 2: Whitespace search
        searchPage.searchForProduct("     ");
        // Verify that the whitespace search also results in a redirection or the search remains unchanged
        Assert.assertTrue(driver.getCurrentUrl().contains("/products"), "Whitespace search did not redirect to the products page.");

        // Additional check: Ensure no unexpected error page loaded
        Assert.assertFalse(driver.getPageSource().contains("404"), "Boundary search input caused a server error.");
        System.out.println("TEST SUCCESS: Empty and whitespace searches handled gracefully (redirected to products page).");
    }

    @Test(description = "P2: Search - Verify handling of special characters (MT-43)")
    public void testSearchWithSpecialCharacters() {
        SearchPage searchPage = new SearchPage();
        searchPage.navigateToHomePage();

        // Use a common set of special characters that might break queries
        String specialChars = "!@#$%^&*()_+-=[]{}\\|;:'\"<>,.?/";
        searchPage.searchForProduct(specialChars);

        // Verification: The expected behavior is likely zero results or a redirection, 
        // as no products should match these characters. We assert that it doesn't crash the page.

        int resultCount = searchPage.getResultCount();

        // Assert that the page title is still valid (not an error page)
        Assert.assertEquals(driver.getTitle(), SEARCH_RESULTS_TITLE, "Special character search resulted in an incorrect page title.");

        // Assert that zero or a very small, non-crashing number of results are returned (0 is ideal)
        Assert.assertTrue(resultCount <= 1, "Special character search returned a large, unexpected number of results.");
        System.out.println("TEST SUCCESS: Special character search handled gracefully with " + resultCount + " results.");
    }
}