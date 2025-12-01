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

public class ContinueShoppingTest {

    WebDriver driver;
    WebDriverWait wait;

    @BeforeMethod
    public void setup() {
        ChromeOptions options = new ChromeOptions();
        options.addArguments("--start-maximized");
        options.addArguments("--disable-notifications");

        driver = new ChromeDriver(options);
        wait = new WebDriverWait(driver, Duration.ofSeconds(10));
    }

    @Test
    public void verifyContinueShoppingAction() {
        // Step 1: Navigate to the application URL (Listing Page)
        String listingUrl = "https://automationexercise.com/products";
        driver.get(listingUrl);

        // Handle the consent popup if it appears immediately
        handleConsentPopup();

        // Step 2: Add any product to the cart from a listing page
        // We target the first visible 'Add to cart' button inside the product info block.
        // Note: We use the direct 'productinfo' block to avoid the 'overlay' buttons which require hover.
        WebElement firstAddToCartBtn = wait.until(ExpectedConditions.presenceOfElementLocated(
                By.xpath("/html/body/section[2]/div[1]/div/div[2]/div/div[2]/div/div[1]/div[2]/div/a")
        ));

        // Scroll to product to ensure visibility
        ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView({behavior: 'smooth', block: 'center'});", firstAddToCartBtn);

        // Use JS click to bypass potential hover issues or ad overlays
        safeClick(firstAddToCartBtn);

        // Step 3: Go to the 'Continue Shopping' button from the modal that appears
        // Wait for the modal ("Added!" success message) to become visible
        WebElement successModal = wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("cartModal")));

        WebElement continueShoppingBtn = successModal.findElement(
                By.xpath("/html/body/section[2]/div[1]/div/div[2]/div/div[1]/div/div/div[3]/button"));

        // Click 'Continue Shopping'
        safeClick(continueShoppingBtn);

        // Step 4: Determine which page is currently displayed
        // Wait for the modal to disappear to ensure the action is complete
        wait.until(ExpectedConditions.invisibilityOf(successModal));

        String currentUrl = driver.getCurrentUrl();
        System.out.println("Current URL after dismissing modal: " + currentUrl);

       // Step 5: Examine the page to ensure browsing can resume
        // Verification 1: The URL should remain on the products page (or exact same page)
       Assert.assertTrue(currentUrl.contains("/products"), "User was redirected away from the listing page!");
       System.out.println("User was not redirected and is still on the page");

        // Verification 2: Verify the product list is still visible and interactable
        WebElement productList = driver.findElement(By.className("features_items"));
        Assert.assertTrue(productList.isDisplayed(), "Product list is not visible, browsing cannot resume.");
        System.out.println("Product list is visible, browsing can resume");

        // Verification 3: Verify the specific 'Add to cart' button is visible again (Modal overlay is gone)
        Assert.assertFalse(firstAddToCartBtn.isDisplayed(), "The product listing is blocked by an overlay.");
        System.out.println("The product listing isn't blocked by an overlay");
    }

  @AfterMethod
    public void tearDown() {
        if (driver != null) {
            driver.quit();
        }
    }

    /**
     * Helper: Handles Consent Popup if present
     */
    public void handleConsentPopup() {
        try {
            WebDriverWait shortWait = new WebDriverWait(driver, Duration.ofSeconds(3));
            WebElement consentButton = shortWait.until(ExpectedConditions.elementToBeClickable(
                    By.xpath("//button[contains(@class, 'consent') or contains(text(), 'Consent') or contains(text(), 'AGREE')]")
            ));
            if (consentButton.isDisplayed()) {
                consentButton.click();
            }
        } catch (Exception e) {
            // Modal not found, ignore
        }
    }

    /**
     * Helper: Safe JS Click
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