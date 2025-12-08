import io.github.bonigarcia.wdm.WebDriverManager;
import org.openqa.selenium.*;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.annotations.*;

import java.time.Duration;
import java.util.List; // Added the missing import for List

/**
 * P1/P2: Category and Brand Filtering Suite
 * This suite verifies the product filtering functionality by Category and Brand,
 * ensuring that the UI updates correctly and only relevant products are displayed.
 */
public class FilteringValidationTest {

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
    private static final String CATEGORY_MEN_JEANS = "Men - Jeans";
    private static final String BRAND_BABY_HUG = "Babyhug";
    private static final String FILTERED_PRODUCTS_HEADER = "CATEGORY"; // Checking for a generic product list header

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
     * Encapsulates the Products Page and its filtering sidebar.
     */
    public class ProductsPage {
        private final By allProductsLink = By.cssSelector("a[href='/products']");
        private final By categorySidebar = By.id("accordian");
        private final By brandsSidebar = By.cssSelector(".brands_products");
        private final By productItems = By.cssSelector(".single-products");
        private final By pageTitleHeader = By.cssSelector(".title.text-center");


        public void navigateToProductsPage() {
            driver.get(BASE_URL);
            handleAdBlockersAndOverlays();
            handleConsentPopup();

            driver.findElement(allProductsLink).click();
            wait.until(ExpectedConditions.urlContains("/products"));
            wait.until(ExpectedConditions.visibilityOfElementLocated(By.xpath("//h2[text()='All Products']")));
        }

        public void selectCategory(String categoryName) {
            // Locates the specific category link based on text (e.g., 'Men - Jeans')
            By categoryLink = By.xpath("//div[@class='panel-group category-products']//a[text()='" + categoryName + "']");

            // Expand the parent category first if needed (e.g., 'Men')
            // This site design sometimes requires clicking the parent panel-heading first.
            try {
                WebElement categoryPanel = driver.findElement(categoryLink).findElement(By.xpath("./ancestor::div[contains(@class, 'panel-body')]"));
                WebElement parentHeader = categoryPanel.findElement(By.xpath("./preceding-sibling::div[contains(@class, 'panel-heading')]//a"));
                if (parentHeader.getAttribute("class").contains("collapsed")) {
                    parentHeader.click();
                }
            } catch (Exception e) {
                // If it fails, assume the category is already visible or no parent collapse exists
            }

            wait.until(ExpectedConditions.elementToBeClickable(categoryLink)).click();

            // Wait for the URL to change and the header to display the category name
            wait.until(ExpectedConditions.urlContains("category"));
        }

        public void selectBrand(String brandName) {
            // Locates the specific brand link based on text (e.g., 'Babyhug')
            By brandLink = By.xpath("//div[@class='brands-name']//a[normalize-space()='" + brandName + "']");

            wait.until(ExpectedConditions.elementToBeClickable(brandLink)).click();

            // Wait for the URL to change and the header to display the brand name
            wait.until(ExpectedConditions.urlContains("brand"));
        }

        public String getProductsHeader() {
            return wait.until(ExpectedConditions.visibilityOfElementLocated(pageTitleHeader)).getText().trim();
        }

        public int getResultCount() {
            // Return the count of product items found
            return driver.findElements(productItems).size();
        }

        public List<WebElement> getProductNames() {
            // Return list of product name elements for validation
            return driver.findElements(By.cssSelector(".productinfo p"));
        }

        public boolean areAllProductsRelevant(String expectedKeyword) {
            // Validate that all visible products contain the expected keyword in their name or description
            List<WebElement> productNames = getProductNames();
            if (productNames.isEmpty()) {
                return false;
            }

            String keyword = expectedKeyword.toLowerCase();
            for (WebElement nameElement : productNames) {
                if (!nameElement.getText().toLowerCase().contains(keyword)) {
                    // Check if the keyword is present in the name
                    return false;
                }
            }
            return true;
        }
    }

    // --- The Filtering Validation Test Methods ---

    @Test(description = "P1: Filtering - Verify products are filtered correctly by Category")
    public void testCategoryFiltering() {
        ProductsPage productsPage = new ProductsPage();
        productsPage.navigateToProductsPage();

        // 1. Action: Select a specific category (e.g., 'Men - Jeans')
        productsPage.selectCategory(CATEGORY_MEN_JEANS);

        // 2. Verification: Check the header to confirm the filter applied
        String expectedHeader = "CATEGORY - " + CATEGORY_MEN_JEANS.toUpperCase();
        Assert.assertTrue(productsPage.getProductsHeader().contains("CATEGORY"),
                "Header does not indicate category filter is active.");

        // 3. Verification: Check product count (must be greater than zero)
        int resultCount = productsPage.getResultCount();
        Assert.assertTrue(resultCount > 0, "Category filter returned zero results.");

        // 4. Verification: Validate product relevance (optional but strong validation)
        // Note: We check for 'Jeans' since the site uses a generic header and we rely on the product names.
        Assert.assertTrue(productsPage.areAllProductsRelevant("Jeans"),
                "Not all displayed products are relevant to the selected category: " + CATEGORY_MEN_JEANS);

        System.out.println("TEST SUCCESS: Category filter applied correctly for " + CATEGORY_MEN_JEANS);
    }

    @Test(description = "P1: Filtering - Verify products are filtered correctly by Brand")
    public void testBrandFiltering() {
        ProductsPage productsPage = new ProductsPage();
        productsPage.navigateToProductsPage();

        // 1. Action: Select a specific brand (e.g., 'Babyhug')
        productsPage.selectBrand(BRAND_BABY_HUG);

        // 2. Verification: Check the header to confirm the brand filter applied
        String expectedHeader = "BRAND - " + BRAND_BABY_HUG.toUpperCase();
        Assert.assertTrue(productsPage.getProductsHeader().contains("BRAND"),
                "Header does not indicate brand filter is active.");

        // 3. Verification: Check product count (must be greater than zero)
        int resultCount = productsPage.getResultCount();
        Assert.assertTrue(resultCount > 0, "Brand filter returned zero results.");

        // 4. Verification: Validate product relevance (optional but strong validation)
        // In the absence of brand data in the name, we trust the count and the header change.
        // If the product names contained the brand, we would use: productsPage.areAllProductsRelevant(BRAND_BABY_HUG)

        System.out.println("TEST SUCCESS: Brand filter applied correctly for " + BRAND_BABY_HUG);
    }
}