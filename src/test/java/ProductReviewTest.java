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

public class ProductReviewTest {

    WebDriver driver;
    WebDriverWait wait;

    @BeforeMethod
    public void setup() {
        // Setup Chrome Options (Recommended to handle some browser popups automatically)
        ChromeOptions options = new ChromeOptions();
        options.addArguments("--start-maximized");
        options.addArguments("--disable-notifications"); // Disables generic browser notifications

        // Initialize Driver (Ensure you have ChromeDriver in your path or use WebDriverManager)
        // If using WebDriverManager: WebDriverManager.chromedriver().setup();
        driver = new ChromeDriver(options);

        // Initialize Explicit Wait (Better than Thread.sleep)
        wait = new WebDriverWait(driver, Duration.ofSeconds(10));

    }

    @Test
    public void verifyProductReviewSubmission() {
        // Step 1: Navigate to the application URL
        String baseUrl = "https://automationexercise.com/products";
        driver.get(baseUrl);

        // HANDLE CONSENT POPUP
        // This runs immediately after page load to clear the modal you mentioned
        handleConsentPopup();

        // Step 2: Go to a product to navigate to the details page
        // We select the first "View Product" button found on the list
        WebElement viewProductBtn = wait.until(ExpectedConditions.elementToBeClickable(By.cssSelector("a[href='/product_details/1']")));

        // Sometimes ads intercept clicks on this site, so we use JS Click to be safe
        safeClick(viewProductBtn);

        // Step 3: Scroll to the 'Write Your Review' section
        WebElement reviewHeader = wait.until(ExpectedConditions.visibilityOfElementLocated(By.xpath("//a[normalize-space()='Write Your Review']")));
        ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView(true);", reviewHeader);

        // Step 4: Populate the Name, Email, and Review text fields
        WebElement nameInput = driver.findElement(By.id("name"));
        WebElement emailInput = driver.findElement(By.id("email"));
        WebElement reviewInput = driver.findElement(By.id("review"));

        nameInput.sendKeys("Test User");
        emailInput.sendKeys("testuser@example.com");
        reviewInput.sendKeys("This is a generated automated test review for the product.");

        // Step 5: Press the 'Submit' button
        WebElement submitBtn = driver.findElement(By.id("button-review"));
        // Scroll specifically to button to ensure it's not covered by a footer ad
        ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView(true);", submitBtn);
        safeClick(submitBtn);

        // Step 6: Observe the subsequent feedback message
        // Expected result: "Thank you for your review."
        WebElement successMessageElement = wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector("div.alert-success span"))); // Locate the success span inside the alert div

        String actualMessage = successMessageElement.getText();
        String expectedMessage = "Thank you for your review.";

        System.out.println("Feedback Message received: " + actualMessage);

        // Assertion
        Assert.assertEquals(actualMessage, expectedMessage, "The success message did not match expectations!");
    }

    @AfterMethod
    public void tearDown() {
        if (driver != null) {
            driver.quit();
        }
    }

    /**
     * Helper method to handle the Consent Modal if it appears.
     * Uses a try-catch block so the test doesn't fail if the modal ISN'T there.
     */
    public void handleConsentPopup() {
        try {
            // Wait briefly for the consent button. The specific class/text depends on the CMP used.
            // On automationexercise.com, looking for a button that says "Consent" or class "fc-cta-consent"
            // Adjust the locator below based on the specific modal appearing (e.g., 'p.fc-button-label')

            // Using a short timeout specifically for this check so we don't waste time if it's not there
            WebDriverWait shortWait = new WebDriverWait(driver, Duration.ofSeconds(3));

            // Common locator for "Consent" buttons in standardized CMPs
            WebElement consentButton = shortWait.until(ExpectedConditions.elementToBeClickable(
                    By.xpath("//button[contains(@class, 'consent') or contains(text(), 'Consent') or contains(text(), 'AGREE')]")
            ));

            if (consentButton.isDisplayed()) {
                consentButton.click();
                System.out.println("Consent modal handled.");
            }
        } catch (Exception e) {
            // If element not found or timeout, assume modal didn't appear and continue test
            System.out.println("No consent modal appeared, continuing test.");
        }
    }

    /**
     * Safely clicks an element using JavaScript if standard click is intercepted
     * (Common issue on sites with ads/overlays)
     */
    public void safeClick(WebElement element) {
        try {
            element.click();
        } catch (Exception e) {
            JavascriptExecutor executor = (JavascriptExecutor) driver;
            executor.executeScript("arguments[0].click();", element);
        }
    }
}