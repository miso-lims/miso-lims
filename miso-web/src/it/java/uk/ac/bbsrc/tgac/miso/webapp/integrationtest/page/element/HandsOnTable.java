package uk.ac.bbsrc.tgac.miso.webapp.integrationtest.page.element;

import static org.openqa.selenium.support.ui.ExpectedConditions.*;
import static uk.ac.bbsrc.tgac.miso.webapp.integrationtest.util.MoreExpectedConditions.textDoesNotContain;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.Keys;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.interactions.Action;
import org.openqa.selenium.interactions.Actions;
import org.openqa.selenium.logging.LogEntry;
import org.openqa.selenium.logging.LogType;
import org.openqa.selenium.support.FindBy;
import org.openqa.selenium.support.PageFactory;
import org.openqa.selenium.support.ui.WebDriverWait;

import com.google.common.base.CharMatcher;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.google.common.collect.Sets;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import uk.ac.bbsrc.tgac.miso.core.util.LimsUtils;

public class HandsOnTable extends AbstractElement {

  private static final Logger log = LoggerFactory.getLogger(HandsOnTable.class);

  /**
   * Records mouse/pointer events received by the page (capture phase on window, so page handlers
   * cannot stop them first), and resets the record. Used to diagnose clicks that have no effect
   */
  private static final String RECORD_MOUSE_EVENTS_SCRIPT = String.join("\n",
      "if (!window.__itEventRecorder) {",
      "  var recorder = window.__itEventRecorder = { counts: {}, last: [] };",
      "  ['pointerdown', 'mousedown', 'pointerup', 'mouseup', 'click'].forEach(function (type) {",
      "    window.addEventListener(type, function (e) {",
      "      var r = window.__itEventRecorder;",
      "      r.counts[type] = (r.counts[type] || 0) + 1;",
      "      var t = e.target;",
      "      r.last.push(type + ' isTrusted=' + e.isTrusted + ' button=' + e.button + ' at ' + e.clientX + ',' + e.clientY",
      "        + ' target=<' + (t && t.tagName ? t.tagName.toLowerCase() : String(t)) + (t && t.id ? ' id=\"' + t.id + '\"' : '')",
      "        + ' class=\"' + (t && typeof t.className === 'string' ? t.className : '') + '\">');",
      "      if (r.last.length > 10) r.last.shift();",
      "    }, true);",
      "  });",
      "}",
      "window.__itEventRecorder.counts = {};",
      "window.__itEventRecorder.last = [];");

  /**
   * Describes the page state relevant to selecting a cell. arguments[0] is the target cell
   */
  private static final String SELECTION_DIAGNOSTICS_SCRIPT = String.join("\n",
      "var cell = arguments[0];",
      "function describe(el) {",
      "  if (!el) return 'null';",
      "  var container = el.closest ? el.closest('.ht_master, .ht_clone_left, .ht_clone_top, .ht_clone_top_left_corner') : null;",
      "  return '<' + el.tagName.toLowerCase() + (el.id ? ' id=\"' + el.id + '\"' : '')",
      "    + ' class=\"' + (typeof el.className === 'string' ? el.className : '') + '\">'",
      "    + ' text=\"' + (el.textContent || '').trim().substring(0, 40) + '\"'",
      "    + ' in ' + (container ? container.className.split(' ')[0] : 'no HOT container');",
      "}",
      "var lines = [];",
      "lines.push('Target cell: ' + describe(cell));",
      "var rect = cell.getBoundingClientRect();",
      "lines.push('Target cell rect: x=' + rect.left + ' y=' + rect.top + ' w=' + rect.width + ' h=' + rect.height",
      "  + ' (viewport ' + window.innerWidth + 'x' + window.innerHeight + ')');",
      "var hit = document.elementFromPoint(rect.left + rect.width / 2, rect.top + rect.height / 2);",
      "lines.push('Element at cell centre: ' + describe(hit)",
      "  + (hit === cell ? ' [is target]' : cell.contains(hit) ? ' [inside target]' : ' [NOT target]'));",
      "var current = document.querySelectorAll('#hotContainer td.current');",
      "lines.push('Cells with class current: ' + current.length);",
      "for (var i = 0; i < current.length; i++) lines.push('  ' + describe(current[i]));",
      "var visible = function (el) { return !!(el.offsetWidth || el.offsetHeight || el.getClientRects().length); };",
      "var dialogs = document.querySelectorAll('.ui-dialog');",
      "for (var i = 0; i < dialogs.length; i++) {",
      "  if (visible(dialogs[i])) {",
      "    var title = dialogs[i].querySelector('.ui-dialog-title');",
      "    lines.push('Visible dialog: \"' + (title ? title.textContent : '') + '\" '",
      "      + (dialogs[i].textContent || '').trim().replace(/\\s+/g, ' ').substring(0, 100));",
      "  }",
      "}",
      "var overlays = document.querySelectorAll('.ui-widget-overlay');",
      "var visibleOverlays = 0;",
      "for (var i = 0; i < overlays.length; i++) if (visible(overlays[i])) visibleOverlays++;",
      "lines.push('Visible modal overlays: ' + visibleOverlays);",
      "var loader = document.getElementById('ajaxLoader');",
      "lines.push('ajaxLoader: ' + (loader ? (visible(loader) ? 'visible' : 'hidden') : 'absent'));",
      "lines.push('Active element: ' + describe(document.activeElement));",
      "lines.push('document.readyState: ' + document.readyState);",
      "var rec = window.__itEventRecorder;",
      "if (rec) {",
      "  lines.push('Mouse events received by page since enterText started: ' + JSON.stringify(rec.counts));",
      "  lines.push('Last ' + rec.last.length + ' events:');",
      "  for (var i = 0; i < rec.last.length; i++) lines.push('  ' + rec.last[i]);",
      "} else {",
      "  lines.push('Mouse event recorder not installed (or page reloaded since)');",
      "}",
      "return lines.join('\\n');");

  private static final By columnHeadingsSelector =
      By.cssSelector("div.ht_master table.htCore span.colHeader:not(.cornerHeader)");
  private static final By inputRowsSelector = By.cssSelector("div.ht_master table.htCore tbody tr");
  private static final By lockedRowsSelector = By.cssSelector("div.ht_clone_left table.htCore tbody tr");
  private static final By inputCellSelector = By.tagName("td");
  private static final By dropdownArrowSelector = By.className("htAutocompleteArrow");
  private static final By activeDropdownSelector =
      By.cssSelector("div.handsontableInputHolder:not([style*='z-index: -1'])");
  private static final By activeCellEditorSelector =
      By.cssSelector("div.handsontableInputHolder:not([style*='z-index: -1']) > textarea");
  private static final By dropdownOptionRowsSelector = By.cssSelector("div.ht_master table.htCore > tbody > tr");
  private final List<String> columnHeadings;


  @FindBy(id = "hotContainer")
  private WebElement hotContainer;

  @FindBy(id = "save")
  private WebElement saveButton;

  @FindBy(id = "ajaxLoader")
  private WebElement ajaxLoader;

  public HandsOnTable(WebDriver driver) {
    super(driver);
    PageFactory.initElements(driver, this);
    this.columnHeadings = hotContainer.findElements(columnHeadingsSelector).stream()
        .map(element -> element.getAttribute("textContent").trim().replace("*", ""))
        .collect(Collectors.toList());
  }

  public List<String> getColumnHeadings() {
    return Lists.newArrayList(columnHeadings);
  }

  public int getRowCount() {
    return hotContainer.findElements(inputRowsSelector).size();
  }

  public String getText(String columnHeading, int rowNum) {
    WebElement cell = getCell(columnHeading, rowNum);
    return cleanAscii(cell.getText());
  }

  /**
   * Enters text into a writable cell. Will fail if the cell is read-only. See
   * {@link #isWritable(String, int)}
   * 
   * @param columnHeading
   * @param rowNum data row number. 0 is the first data row
   * @param text text to enter. Only ASCII characters are accepted
   * @throws IllegalArgumentException if text contains non-ASCII characters
   */
  public void enterText(String columnHeading, int rowNum, String text) {
    if (LimsUtils.isStringEmptyOrNull(text)) {
      clearField(columnHeading, rowNum);
      return;
    }
    if (!text.equals(cleanAscii(text))) {
      throw new IllegalArgumentException("text contains non-ASCII characters");
    }
    cancelEditing();
    recordMouseEvents();
    int[] clicksSent = {0};
    // Re-find the cell and retry the click on each poll in case the table re-rendered and the click
    // was lost
    try {
      new WebDriverWait(getDriver(), 10)
          .ignoring(StaleElementReferenceException.class)
          .until((driver) -> {
            WebElement cell = getCell(columnHeading, rowNum);
            if (isCurrent(cell)) {
              return true;
            }
            cell.click();
            clicksSent[0]++;
            return isCurrent(getCell(columnHeading, rowNum));
          });
    } catch (TimeoutException e) {
      String diagnostics = getSelectionDiagnostics(columnHeading, rowNum, clicksSent[0]);
      log.error(diagnostics);
      throw new TimeoutException(diagnostics, e);
    }
    WebElement cellEditor = findElementIfExists(activeCellEditorSelector);
    if (cellEditor == null) {
      new Actions(getDriver()).sendKeys(Keys.ENTER).build().perform();
      waitUntil(presenceOfElementLocated(activeCellEditorSelector));
      cellEditor = getDriver().findElement(activeCellEditorSelector);
    }
    cellEditor.clear();
    waitUntil(textToBe(activeCellEditorSelector, ""));
    cellEditor.sendKeys(text);
    waitUntil(attributeToBe(activeCellEditorSelector, "value", text));
    cellEditor.sendKeys(Keys.ENTER);
    waitUntil(invisibilityOf(cellEditor));
  }

  private static boolean isCurrent(WebElement cell) {
    return cell.getAttribute("class").contains("current");
  }

  /**
   * Installs (if needed) and resets the page's mouse event recorder. Never fails the test
   */
  private void recordMouseEvents() {
    try {
      ((JavascriptExecutor) getDriver()).executeScript(RECORD_MOUSE_EVENTS_SCRIPT);
    } catch (RuntimeException e) {
      log.warn("Failed to install mouse event recorder", e);
    }
  }

  /**
   * Collects page state to explain why a cell could not be selected. Each part is collected
   * separately, and failures are reported in place, so that diagnostics never hide the original
   * error
   */
  private String getSelectionDiagnostics(String columnHeading, int rowNum, int clicksSent) {
    StringBuilder sb = new StringBuilder();
    sb.append("Failed to select cell in column '").append(columnHeading).append("', row ").append(rowNum);
    sb.append("\nClicks sent by WebDriver: ").append(clicksSent);
    try {
      List<WebElement> masterRows = hotContainer.findElements(inputRowsSelector);
      List<WebElement> lockedRows = hotContainer.findElements(lockedRowsSelector);
      sb.append("\nColumn index: ").append(columnHeadings.indexOf(columnHeading))
          .append(" of ").append(columnHeadings.size()).append(" headings read when the table was created");
      sb.append("\nRows rendered: master=").append(masterRows.size()).append(", locked=").append(lockedRows.size());
      if (rowNum < masterRows.size()) {
        sb.append("\nCells in master row: ").append(masterRows.get(rowNum).findElements(inputCellSelector).size());
      }
      if (rowNum < lockedRows.size()) {
        sb.append("\nCells in locked row: ").append(lockedRows.get(rowNum).findElements(inputCellSelector).size());
      }
    } catch (RuntimeException e) {
      sb.append("\nFailed to count rows/cells: ").append(e);
    }
    try {
      WebElement cell = getCell(columnHeading, rowNum);
      sb.append("\n").append(((JavascriptExecutor) getDriver()).executeScript(SELECTION_DIAGNOSTICS_SCRIPT, cell));
    } catch (RuntimeException e) {
      sb.append("\nFailed to collect page state: ").append(e);
    }
    try {
      List<LogEntry> entries = getDriver().manage().logs().get(LogType.BROWSER).getAll();
      sb.append("\nBrowser console (").append(entries.size()).append(" entries):");
      for (LogEntry entry : entries) {
        sb.append("\n  ").append(entry);
      }
    } catch (RuntimeException e) {
      sb.append("\nFailed to read browser console: ").append(e);
    }
    return sb.toString();
  }

  public void clearField(String columnHeading, int rowNum) {
    WebElement cell = getCell(columnHeading, rowNum);
    new Actions(getDriver())
        .click(cell)
        .sendKeys(Keys.DELETE)
        .sendKeys(Keys.ESCAPE)
        .build().perform();
  }

  /**
   * Check if a cell is writable
   * 
   * @param columnHeading
   * @param rowNum
   * @return true if the cell is writable, false if it is read-only
   */
  public boolean isWritable(String columnHeading, int rowNum) {
    startEditing(columnHeading, rowNum);
    boolean writable = findElementIfExists(activeCellEditorSelector) != null;
    cancelEditing();
    return writable;
  }

  public Set<String> getDropdownOptions(String columnHeading, int rowNum) {
    WebElement cell = getCell(columnHeading, rowNum);
    cancelEditing();
    List<WebElement> elements = cell.findElements(dropdownArrowSelector);
    if (elements.isEmpty()) {
      throw new IllegalArgumentException("Column '%s' is not a dropdown");
    }
    WebElement dropdownArrow = elements.get(0);
    dropdownArrow.click();
    WebElement dropdown = hotContainer.findElement(activeDropdownSelector);

    // HOT may not render all options if there are too many; scroll through and collect all values
    // (options near top may be removed as you scroll down as well)
    // Results may also come out of order as cells are not always rendered in order
    Action down = new Actions(getDriver()).sendKeys(Keys.DOWN).build();
    List<WebElement> newOptionRows = dropdown.findElements(dropdownOptionRowsSelector);
    Set<String> options = Sets.newHashSet();
    boolean hadNew;
    do {
      hadNew = false;
      for (int i = 0; i < newOptionRows.size(); i++) {
        String option = getOptionLabelFromMenuRow(newOptionRows.get(i));
        if (options.add(option)) {
          hadNew = true;
        }
        down.perform();
      }
      newOptionRows = dropdown.findElements(dropdownOptionRowsSelector);
    } while (hadNew);

    cancelEditing();
    return options;
  }

  private String getOptionLabelFromMenuRow(WebElement menuRow) {
    WebElement menuCell = menuRow.findElement(By.tagName("td"));
    return cleanAscii(menuCell.getText());
  }

  private void startEditing(String columnHeading, int rowNum) {
    WebElement cell = getCell(columnHeading, rowNum);
    cell.click();
    new Actions(getDriver())
        .sendKeys(Keys.F2)
        .build().perform();
  }

  private void cancelEditing() {
    new Actions(getDriver())
        .sendKeys(Keys.ESCAPE)
        .build().perform();
  }

  /**
   * Use with old HOT interface (HotTargets) only. Those using the new bulk interface (BulkTargets)
   * should implement BulkPage and use its save method instead
   * 
   * @param confirmRequired
   * @return
   */
  @Deprecated
  public HandsOnTableSaveResult save() {
    return save(false);
  }

  /**
   * Use with old HOT interface (HotTargets) only. Those using the new bulk interface (BulkTargets)
   * should implement BulkPage and use its save method instead
   * 
   * @param confirmRequired
   * @return
   */
  @Deprecated
  public HandsOnTableSaveResult save(boolean confirmRequired) {
    saveButton.click();
    if (confirmRequired) {
      WebElement okButton = getDriver().findElement(By.id("ok"));
      okButton.click();
      waitUntil(invisibilityOf(okButton));
    }
    waitUntil(invisibilityOf(ajaxLoader));
    return new HandsOnTableSaveResult(getDriver(), this);
  }

  /**
   * Remove non-ASCII characters from a String. This is mainly to get rid of the dropdown arrow that
   * becomes part of the text
   * 
   * @param option String to clean
   * @return cleaned String
   */
  private static String cleanAscii(String option) {
    return CharMatcher.ascii().retainFrom(option)
        .trim();
  }

  protected WebElement getCell(String columnHeading, int rowNum) {
    int colNum = columnHeadings.indexOf(columnHeading);
    if (colNum == -1) {
      throw new IllegalArgumentException("Column " + columnHeading + " doesn't exist");
    }
    List<WebElement> lockedRows = hotContainer.findElements(lockedRowsSelector);
    if (!lockedRows.isEmpty()) {
      WebElement lockedRow = lockedRows.get(rowNum);
      List<WebElement> lockedCells = lockedRow.findElements(inputCellSelector);
      if (lockedCells.size() > colNum) {
        return lockedCells.get(colNum);
      }
    }
    WebElement row = hotContainer.findElements(inputRowsSelector).get(rowNum);
    List<WebElement> cells = row.findElements(inputCellSelector);
    return cells.get(colNum);
  }

  public Map<Integer, Set<String>> getInvalidCellsByRow() {
    Map<Integer, Set<String>> all = Maps.newHashMap();
    for (int row = 0; row < getRowCount(); row++) {
      Set<String> invalid = getInvalidCells(row);
      if (!invalid.isEmpty()) {
        all.put(row, invalid);
      }
    }
    return all;
  }

  public Set<String> getInvalidCells(int rowNum) {
    Set<String> invalid = Sets.newHashSet();
    for (int i = 0; i < columnHeadings.size(); i++) {
      String column = columnHeadings.get(i);
      WebElement cell = getCell(column, rowNum);
      if (cell.getAttribute("class").contains("htInvalid")) {
        invalid.add(column);
      }
    }
    return invalid;
  }

  public void waitForSearch(String resultColumnHeading, int rowNum) {
    WebElement resultField = getCell(resultColumnHeading, rowNum);
    waitUntil(textDoesNotContain(resultField, "searching..."));
  }

}
