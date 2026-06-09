package com.selenium.miniproject;
import org.openqa.selenium.*;
import org.openqa.selenium.chrome.*;
import org.openqa.selenium.edge.*;
import org.openqa.selenium.firefox.FirefoxDriver;
import org.openqa.selenium.support.ui.*;
import org.testng.Assert;
import org.testng.annotations.*;
import org.testng.asserts.SoftAssert;
import java.io.File;
import java.nio.file.*;
import java.text.SimpleDateFormat;
import java.time.Duration;
import java.util.Date;
import java.util.List;

public class CognizantSearchTest {
    private static final String URL     = "https://www.google.com/";
    private static final String KEYWORD = "Cognizant";
    private static final int    TIMEOUT = 15;
    private static final String SS_DIR  = System.getProperty("user.dir") + "/screenshots/";
    private WebDriver driver;
    private String    searchResultsUrl;
    SoftAssert sa = new SoftAssert();
    @Parameters("browser")
    @BeforeClass(alwaysRun = true)
    public void setUp(@Optional("chrome") String browser) {
        if (browser.equalsIgnoreCase("edge")) {
            driver = new EdgeDriver();
        } else if (browser.equalsIgnoreCase("firefox")) {
            driver = new FirefoxDriver();
        } else {
            ChromeOptions opt = new ChromeOptions();
            opt.addArguments("--start-maximized","--disable-blink-features=AutomationControlled");
            opt.setExperimentalOption("excludeSwitches", new String[]{"enable-automation"});
            driver = new ChromeDriver(opt);
        }
        driver.manage().deleteAllCookies();
        driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(10));
        driver.manage().window().maximize(); // no need controlled by options class
        driver.get(URL);
        waitForTitle("Google");
        System.out.println("Browser: " + browser.toUpperCase() + " | URL: " + URL);
    }
    @AfterClass(alwaysRun = true)
    public void tearDown() {
        if (driver != null) driver.quit();
        System.out.println("Browser closed.");
    }
    // TC01: Print all links on Google homepage
    @Test(priority = 1)
    public void TC01_OpenGoogleAndFindLinks() {
        try {
            List<WebElement> links = driver.findElements(By.tagName("a"));
            System.out.println("[TC01] Total links: " + links.size());
            for (int i = 0; i < links.size(); i++)
                System.out.printf("%-4d | %-40s | %s%n", i + 1,
                        links.get(i).getText().trim(), links.get(i).getAttribute("href"));
            fullPageScreenshot("TC01_HomePage");
            sa.assertFalse(links.isEmpty(), "No links found on Google homepage!");
        } catch (Exception e) {
            Assert.fail(e.getMessage());
        } finally {
            sa.assertAll();
        }
    }
    // TC02: Type keyword and capture suggestions
    @Test(priority = 2)
    public void TC02_TypeAndCaptureSuggestions() {
        try {
            WebElement box = waitForClick(By.name("q"));
            box.clear();
            box.sendKeys(KEYWORD);
            pause(2000);                    // wait
            fullPageScreenshot("TC02_Suggestions");

            List<WebElement> suggestions = driver.findElements(By.cssSelector("ul[role='listbox'] li"));
            if (suggestions.isEmpty())
                suggestions = driver.findElements(By.cssSelector("[role='option']"));
            System.out.println("[TC02] Suggestions: " + suggestions.size());
            suggestions.stream().map(s -> s.getText().trim())
                    .filter(t -> !t.isEmpty()).forEach(System.out::println);

            sa.assertEquals(box.getAttribute("value"), KEYWORD, "Search box text mismatch!");
            sa.assertFalse(suggestions.isEmpty(), "No suggestions displayed!");
        } catch (Exception e) {
            Assert.fail(e.getMessage());
        }
        finally {
            sa.assertAll();
        }
    }
    // TC03: Search and verify All tab
    @Test(priority = 3)
    public void TC03_SearchAndAllTab() {
        try {
            WebElement box = waitForClick(By.name("q"));
            box.clear();
            box.sendKeys(KEYWORD, Keys.ENTER);
            waitForTitle(KEYWORD);          // no pause needed — waitForTitle already blocks
            clickTab("All");
            pause(1500);                    // wait for results to load after tab click
            fullPageScreenshot("TC03_AllTab");
            searchResultsUrl = driver.getCurrentUrl();
            sa.assertTrue(searchResultsUrl.toLowerCase().contains("cognizant"), "URL missing 'cognizant'");
        } catch (Exception e) {
            Assert.fail(e.getMessage());
        }
        finally {
            sa.assertAll();
        }
    }
    // TC04: News tab
    @Test(priority = 4)
    public void TC04_NewsTab() {
        try {
            ensureOnResultsPage();
            clickTab("News");
            pause(2000);                    // wait for news results to load

            fullPageScreenshot("TC04_NewsTab");
            String url = driver.getCurrentUrl().toLowerCase();
            sa.assertTrue(url.contains("tbm=nws") || url.contains("udm="), "Not on News tab! URL: " + url);
        } catch (Exception e) {
            Assert.fail(e.getMessage());
        }
        finally { sa.assertAll(); }
    }
    // TC05: Images tab
    @Test(priority = 5)
    public void TC05_ImagesTab() {
        try {
            ensureOnResultsPage();
            clickTab("Images");
            pause(2000);                    // wait for image results to load
            fullPageScreenshot("TC05_ImagesTab");
            String url = driver.getCurrentUrl().toLowerCase();
            sa.assertTrue(url.contains("google.com") && url.contains("cognizant"), "Not on Images tab! URL: " + url);
        } catch (Exception e) {
            Assert.fail(e.getMessage());
        }
        finally {
            sa.assertAll(); }
    }
    // TC06: Videos tab
    @Test(priority = 6)
    public void TC06_VideosTab() {
        try {
            ensureOnResultsPage();
            clickTab("Videos");
            pause(2000);                    // wait for video results to load
            fullPageScreenshot("TC06_VideosTab");
            String url = driver.getCurrentUrl().toLowerCase();
            sa.assertTrue(url.contains("tbm=vid") || url.contains("udm="), "Not on Videos tab! URL: " + url);
        } catch (Exception e) {
            Assert.fail(e.getMessage());
        }
        finally { sa.assertAll(); }
    }
    private void ensureOnResultsPage() {
        if (searchResultsUrl == null) {
            WebElement box = waitForClick(By.name("q"));
            box.clear();
            box.sendKeys(KEYWORD, Keys.ENTER);
            waitForTitle(KEYWORD);
            searchResultsUrl = driver.getCurrentUrl();
        } else {
            driver.get(searchResultsUrl);
            pause(1500);                    // wait for page to settle after direct navigation
        }
    }
    private void clickTab(String tab) {
        List<By> locators = List.of(
                By.xpath("//div[@role='navigation']//a[normalize-space(text())='" + tab + "']"),
                By.xpath("//a[contains(@href,'tbm') and contains(text(),'" + tab + "')]"),
                By.linkText(tab),
                By.partialLinkText(tab)
        );
        for (By loc : locators) {
            try {
                List<WebElement> els = driver.findElements(loc);
                if (!els.isEmpty()) {
                    ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView(true);", els.get(0));
                    try { els.get(0).click(); }
                    catch (ElementClickInterceptedException e) {
                        ((JavascriptExecutor) driver).executeScript("arguments[0].click();", els.get(0));
                    }
                    System.out.println("[INFO] Clicked tab: " + tab);
                    return;
                }
            } catch (Exception ignored) {}
        }
        System.out.println("[WARN] Tab not found: " + tab);
    }
    private void fullPageScreenshot(String name) {
        try {
            ((JavascriptExecutor) driver).executeScript("window.scrollTo(0,0);");
            pause(500);
            String filename = name + "_" + new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date()) + ".png";
            File dest = new File(SS_DIR + filename);
            Files.createDirectories(dest.getParentFile().toPath());
            File src = ((TakesScreenshot) driver).getScreenshotAs(OutputType.FILE);
            Files.copy(src.toPath(), dest.toPath(), StandardCopyOption.REPLACE_EXISTING);
            System.out.println("[SCREENSHOT] " + dest.getName());
        } catch (Exception e) {
            System.err.println("[SCREENSHOT ERROR] " + e.getMessage());
        }
    }
    private WebElement waitForClick(By by) {
        return new WebDriverWait(driver, Duration.ofSeconds(TIMEOUT))
                .until(ExpectedConditions.elementToBeClickable(by));
    }
    private void waitForTitle(String text) {
        new WebDriverWait(driver, Duration.ofSeconds(TIMEOUT))
                .until(ExpectedConditions.titleContains(text));
    }
    private void pause(int ms) {
        try { Thread.sleep(ms); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }
}
