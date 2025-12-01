import io.github.bonigarcia.wdm.WebDriverManager;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.time.Duration;

public class TenYearExpPRT {

    private WebDriver driver;
    private WebDriverWait wait;

    // Test Data
    private final String BASE_URL = "https://automationexercise.com/products";
    private final String TEST_NAME = "QA Expert";
    private final String TEST_EMAIL = "qa_expert@example.com";
    private final String TEST_REVIEW = "This is a high-quality automated test review checking for submission success.";
    private final String EXPECTED_SUCCESS_MSG = "Thank you for your review.";

    @BeforeMethod
    public void setup() {
        // Setup WebDriver using WebDriverManager (handles driver binaries automatically)
        WebDriverManager.chromedriver().setup();

        // Configure Chrome Options to reduce flakiness
        ChromeOptions options = new ChromeOptions();
        options.addArguments("--start-maximized");
        options.addArguments("--disable-notifications"); // Blocks native browser alerts
        options.addArguments("--disable-popup-blocking");

        // Strategy to handle page load timeouts if ads hang the network
        options.setPageLoadStrategy(org.openqa.selenium.PageLoadStrategy.NORMAL);

        driver = new ChromeDriver(options);

        // specific explicit wait
        wait = new WebDriverWait(driver, Duration.ofSeconds(10));
    }

    @Test
    public void verifyProductReviewSubmission() {
        // 1. Navigate to URL
        driver.get(BASE_URL);

        // PRO TIP: Handle the Consent Modal immediately if it appears.
        // We wrap this in a try-catch because it might not appear on every run.
        handleConsentPopup();

        // 2. Go to a product details page
        // We use the first 'View Product' button found.
        WebElement viewProductBtn = wait.until(ExpectedConditions.elementToBeClickable(
                By.xpath("(//a[contains(text(), 'View Product')])[1]")));

        // Using JS Scroll avoids "Element is not clickable at point" errors common with footer ads
        scrollToElement(viewProductBtn);
        viewProductBtn.click();

        // Ad Handling: Sometimes clicking 'View Product' triggers a Google Vignette (interstitial)
        // We might need to refresh or dismiss it. A simple approach for this site is verifying we moved pages.
        String currentUrl = driver.getCurrentUrl();
        if(currentUrl.contains("#google_vignette")) {
            driver.navigate().refresh(); // Quick hack to dismiss generic ad overlays on this specific site
            handleConsentPopup(); // Check consent again after refresh
        }

        // 3. Scroll to 'Write Your Review' section
        WebElement reviewHeader = wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.xpath("//a[contains(text(), 'Write Your Review')]")));
        scrollToElement(reviewHeader);

        // 4. Populate Fields
        WebElement nameInput = driver.findElement(By.id("name"));
        WebElement emailInput = driver.findElement(By.id("email"));
        WebElement reviewInput = driver.findElement(By.id("review"));

        nameInput.sendKeys(TEST_NAME);
        emailInput.sendKeys(TEST_EMAIL);
        reviewInput.sendKeys(TEST_REVIEW);

        // 5. Press Submit
        WebElement submitBtn = driver.findElement(By.id("button-review"));
        // Using JS click is often safer for Submit buttons obscured by floating generic ads
        safeJavaScriptClick(submitBtn);

        // 6. Observe Feedback
        WebElement successAlert = wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.xpath("//span[contains(text(), 'Thank you for your review.')]")));

        // Assertions
        Assert.assertTrue(successAlert.isDisplayed(), "Success message was not displayed.");
        Assert.assertEquals(successAlert.getText(), EXPECTED_SUCCESS_MSG, "Message text did not match expected.");
    }

    @AfterMethod
    public void tearDown() {
        if (driver != null) {
            driver.quit();
        }
    }

    // --- Helper Methods (The "10 Years Experience" touch) ---

    /**
     * Handles the "Consent" overlay often found on automationexercise.com
     * using a generic locator strategy for consent buttons.
     */
    private void handleConsentPopup() {
        try {
            // Short wait for modal - we don't want to wait 10s if it's not there
            WebDriverWait shortWait = new WebDriverWait(driver, Duration.ofSeconds(3));

            // Common selector for Google/CMP consent buttons
            WebElement consentBtn = shortWait.until(ExpectedConditions.elementToBeClickable(
                    By.xpath("//p[contains(@class, 'fc-button-label') and contains(text(), 'Consent')]")));

            consentBtn.click();
            System.out.println("Consent modal handled.");
        } catch (Exception e) {
            // Modal did not appear, proceed with test
            System.out.println("Consent modal did not appear or was not clickable.");
        }
    }

    /**
     * Scrolls an element into view using JavaScript.
     * much more reliable than Actions class for pages with sticky headers/footers.
     */
    private void scrollToElement(WebElement element) {
        ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView({block: 'center'});", element);
    }

    /**
     * Clicks an element using JavaScript.
     * Bypasses 'ElementClickInterceptedException' caused by floating ads.
     */
    private void safeJavaScriptClick(WebElement element) {
        ((JavascriptExecutor) driver).executeScript("arguments[0].click();", element);
    }
}