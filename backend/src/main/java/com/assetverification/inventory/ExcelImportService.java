package com.assetverification.inventory;

import com.assetverification.department.DepartmentConstants;
import com.assetverification.inventory.InventoryItem.ItemStatus;
import com.assetverification.user.User;
import com.assetverification.user.UserRepository;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class ExcelImportService {

    private final InventoryRepository inventoryRepository;
    private final UserRepository userRepository;

    public ExcelImportService(InventoryRepository inventoryRepository, UserRepository userRepository) {
        this.inventoryRepository = inventoryRepository;
        this.userRepository = userRepository;
    }

    public List<InventoryItem> importFromExcel(MultipartFile file) throws Exception {
        List<InventoryItem> importedItems = new ArrayList<>();
        try (InputStream is = file.getInputStream(); Workbook workbook = new XSSFWorkbook(is)) {
            Sheet sheet = workbook.getSheetAt(0);
            int headerRowCount = findHeaderRow(sheet);
            for (int i = headerRowCount + 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null)
                    continue;
                String assetTagNumber = getCellStringValue(row.getCell(1));
                if (assetTagNumber == null || assetTagNumber.isEmpty())
                    continue;

                // Normalize department (handles short-forms like CSE, CHEM ENG, etc.)
                String rawDepartment = getCellStringValue(row.getCell(5));
                String normalizedDepartment = DepartmentConstants.normalize(rawDepartment);

                // Auto-match indentor (custodian) by full name
                String indentorName = getCellStringValue(row.getCell(7));
                Long custodianId = null;
                if (indentorName != null && !indentorName.isEmpty()) {
                    Optional<User> custodian = userRepository.findByFullNameIgnoreCase(indentorName);
                    if (custodian.isPresent()) {
                        custodianId = custodian.get().getId();
                    }
                }

                InventoryItem item = InventoryItem.builder()
                        .serialNumber(getCellIntValue(row.getCell(0)))
                        .assetTagNumber(assetTagNumber)
                        .assetName(getCellStringValue(row.getCell(2)))
                        .totalQty(getCellIntValue(row.getCell(3)))
                        .supplierName(getCellStringValue(row.getCell(4)))
                        .department(normalizedDepartment)
                        .fundsFrom(getCellStringValue(row.getCell(6)))
                        .indentorName(indentorName)
                        .poNumber(getCellStringValue(row.getCell(8)))
                        .assetLocation(getCellStringValue(row.getCell(9)))
                        .warrantyDetails(getCellStringValue(row.getCell(10)))
                        .presentLocation(getCellStringValue(row.getCell(11)))
                        .verificationRemarks(getCellStringValue(row.getCell(12)))
                        .comments(getCellStringValue(row.getCell(13)))
                        .status(ItemStatus.NOT_VERIFIED)
                        .custodianId(custodianId)
                        .build();
                importedItems.add(inventoryRepository.save(item));
            }
        }
        return importedItems;
    }

    private int findHeaderRow(Sheet sheet) {
        for (int i = 0; i <= Math.min(5, sheet.getLastRowNum()); i++) {
            Row row = sheet.getRow(i);
            if (row == null)
                continue;
            for (Cell cell : row) {
                String value = getCellStringValue(cell);
                if (value != null && value.toLowerCase().contains("asset tag"))
                    return i;
            }
        }
        return 0;
    }

    private String getCellStringValue(Cell cell) {
        if (cell == null)
            return null;
        switch (cell.getCellType()) {
            case STRING:
                return cell.getStringCellValue().trim();
            case NUMERIC:
                if (DateUtil.isCellDateFormatted(cell))
                    return cell.getLocalDateTimeCellValue().toString();
                double numVal = cell.getNumericCellValue();
                if (numVal == Math.floor(numVal))
                    return String.valueOf((long) numVal);
                return String.valueOf(numVal);
            case BOOLEAN:
                return String.valueOf(cell.getBooleanCellValue());
            default:
                return null;
        }
    }

    private Integer getCellIntValue(Cell cell) {
        if (cell == null)
            return null;
        try {
            if (cell.getCellType() == CellType.NUMERIC)
                return (int) cell.getNumericCellValue();
            if (cell.getCellType() == CellType.STRING) {
                String val = cell.getStringCellValue().trim();
                if (!val.isEmpty())
                    return Integer.parseInt(val);
            }
        } catch (NumberFormatException ignored) {
        }
        return null;
    }
}
