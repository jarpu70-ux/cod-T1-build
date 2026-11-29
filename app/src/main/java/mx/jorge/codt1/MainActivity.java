package mx.jorge.codt1;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ContentValues;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.MediaStore;
import android.provider.Settings;
import android.text.InputType;
import android.view.DragEvent;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewConfiguration;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.google.mlkit.vision.barcode.common.Barcode;
import com.google.mlkit.vision.codescanner.GmsBarcodeScanner;
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions;
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

public final class MainActivity extends Activity {
    private enum Origin { HOME, T1, T2 }

    private final ExecutorService background = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());
    private CatalogStore catalog;
    private GmsBarcodeScanner scanner;
    private Uri lastSavedImage;
    private Runnable currentBackAction;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        catalog = new CatalogStore(this);
        GmsBarcodeScannerOptions options = new GmsBarcodeScannerOptions.Builder()
                .setBarcodeFormats(
                        Barcode.FORMAT_EAN_13,
                        Barcode.FORMAT_EAN_8,
                        Barcode.FORMAT_UPC_A,
                        Barcode.FORMAT_UPC_E,
                        Barcode.FORMAT_CODE_128)
                .enableAutoZoom()
                .build();
        scanner = GmsBarcodeScanning.getClient(this, options);
        showHome();
    }

    @Override
    protected void onDestroy() {
        background.shutdownNow();
        super.onDestroy();
    }

    @Override
    public void onBackPressed() {
        if (currentBackAction != null) currentBackAction.run();
        else super.onBackPressed();
    }

    private void showHome() {
        currentBackAction = null;
        LinearLayout content = screen("COD");

        ImageView logo = new ImageView(this);
        logo.setImageResource(R.mipmap.ic_launcher);
        logo.setAdjustViewBounds(true);
        LinearLayout.LayoutParams logoParams = new LinearLayout.LayoutParams(dp(116), dp(116));
        logoParams.gravity = Gravity.CENTER_HORIZONTAL;
        logoParams.setMargins(0, 0, 0, dp(12));
        content.addView(logo, logoParams);

        TextView intro = body("Catálogo autónomo. Selecciona una fórmula o escanea un código.");
        intro.setGravity(Gravity.CENTER);
        content.addView(intro);

        Button t1 = primaryButton("T1 · CODE 128");
        t1.setOnClickListener(v -> showT1Products(catalog.getT1()));
        content.addView(t1);

        Button t2 = primaryButton("T2 · EAN-13");
        t2.setOnClickListener(v -> showT2Products(catalog.getT2()));
        content.addView(t2);

        Button scannerButton = accentButton("Escanear código");
        scannerButton.setOnClickListener(v -> scanBarcode());
        content.addView(scannerButton);

        Button scannedCatalog = primaryButton("Catálogo");
        scannedCatalog.setOnClickListener(v -> showScannedCatalog());
        content.addView(scannedCatalog);

        Button trash = secondaryButton("Papelera");
        trash.setOnClickListener(v -> showTrash());
        content.addView(trash);

        Button restore = secondaryButton("Restaurar catálogo original");
        restore.setOnClickListener(v -> confirmRestore());
        content.addView(restore);

        Button t3 = secondaryButton("T3 · Próximamente");
        t3.setEnabled(false);
        content.addView(t3);
        setScreen(content);
    }

    private void showT1Products(List<CatalogStore.T1Item> products) {
        currentBackAction = this::showHome;
        LinearLayout content = screen("T1 · CODE 128");
        content.addView(body("Selecciona un producto. Para ordenarlo, mantenlo presionado y arrástralo. Para enviarlo a la papelera, mantenlo inmóvil durante dos segundos."));
        LinearLayout productList = verticalProductList();
        for (CatalogStore.T1Item product : products) {
            Button button = primaryButton(product.name);
            button.setTag(product.id);
            bindProductButton(button,
                    () -> showT1Editor(product),
                    () -> confirmMoveToTrash(product.name,
                            () -> catalog.moveT1ToTrash(product.id),
                            () -> showT1Products(catalog.getT1())),
                    true);
            productList.addView(button);
        }
        enableProductDrop(productList, true);
        content.addView(productList);
        Button add = accentButton("Agregar otro código");
        add.setOnClickListener(v -> showT1Editor(null));
        content.addView(add);
        Button back = secondaryButton("Volver");
        back.setOnClickListener(v -> showHome());
        content.addView(back);
        setScreen(content);
    }

    private void showT1Editor(CatalogStore.T1Item product) {
        currentBackAction = () -> showT1Products(catalog.getT1());
        boolean isNew = product == null;
        LinearLayout content = screen(isNew ? "T1 · Código nuevo" : "T1 · " + product.name);
        content.addView(body("Los campos deben contener 7, 6 y 5 cifras. Los ceros iniciales se conservarán."));

        EditText name = textField(isNew ? "" : product.name);
        name.setHint("NOMBRE DEL PRODUCTO");
        EditText code = numericField("Código · 7 dígitos", isNew ? "" : product.code);
        EditText price = numericField("Precio · 6 dígitos", isNew ? "" : product.price);
        EditText weight = numericField("Peso kg · 5 dígitos", isNew ? "" : product.weight);
        content.addView(name);
        content.addView(code);
        content.addView(price);
        content.addView(weight);

        Button reset = secondaryButton("Restablecer valores originales");
        reset.setOnClickListener(v -> {
            CatalogStore.T1Item original = isNew ? null : catalog.getOriginalT1(product.id);
            CatalogStore.T1Item values = original != null ? original : product;
            name.setText(values == null ? "" : values.name);
            code.setText(values == null ? "" : values.code);
            price.setText(values == null ? "" : values.price);
            weight.setText(values == null ? "" : values.weight);
            toast(original != null ? "Valores originales recuperados." : "Campos restablecidos.");
        });
        content.addView(reset);

        Button save = primaryButton("Guardar y generar");
        save.setOnClickListener(v -> {
            String productName = requireName(name.getText().toString());
            if (productName == null) return;
            String b = code.getText().toString().trim();
            String c = price.getText().toString().trim();
            String d = weight.getText().toString().trim();
            try {
                String finalCode = FormulaEngine.calculateT1(b, c, d);
                String id = isNew ? catalog.newId("t1") : product.id;
                CatalogStore.T1Item savedProduct = new CatalogStore.T1Item(id, productName, b, c, d);
                catalog.saveT1(savedProduct);
                showCodeReview(productName, finalCode, BarcodeKind.CODE128, Origin.T1, true,
                        () -> showT1Editor(savedProduct));
            } catch (IllegalArgumentException error) {
                showAlert("Revisa las cifras", error.getMessage());
            }
        });
        content.addView(save);

        Button back = secondaryButton("Volver");
        back.setOnClickListener(v -> showT1Products(catalog.getT1()));
        content.addView(back);
        setScreen(content);
    }

    private void showT2Products(List<CatalogStore.T2Item> products) {
        currentBackAction = this::showHome;
        LinearLayout content = screen("T2 · EAN-13");
        content.addView(body("Selecciona un producto. Para ordenarlo, mantenlo presionado y arrástralo. Para enviarlo a la papelera, mantenlo inmóvil durante dos segundos."));
        LinearLayout productList = verticalProductList();
        for (CatalogStore.T2Item product : products) {
            Button button = primaryButton(product.name);
            button.setTag(product.id);
            bindProductButton(button,
                    () -> showT2Editor(product),
                    () -> confirmMoveToTrash(product.name,
                            () -> catalog.moveT2ToTrash(product.id),
                            () -> showT2Products(catalog.getT2())),
                    true);
            productList.addView(button);
        }
        enableProductDrop(productList, false);
        content.addView(productList);
        Button add = accentButton("Agregar otro código");
        add.setOnClickListener(v -> showT2Editor(null));
        content.addView(add);
        Button back = secondaryButton("Volver");
        back.setOnClickListener(v -> showHome());
        content.addView(back);
        setScreen(content);
    }

    private LinearLayout verticalProductList() {
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(0, 0, 0, dp(4));
        return list;
    }

    private void bindProductButton(Button button, Runnable clickAction, Runnable holdAction,
                                   boolean draggable) {
        button.setOnClickListener(v -> clickAction.run());
        final boolean[] holding = {false};
        final boolean[] dragging = {false};
        final float[] start = new float[2];
        final long[] pressedAt = new long[1];
        final int slop = ViewConfiguration.get(this).getScaledTouchSlop();
        final Runnable twoSecondHold = () -> {
            if (!holding[0] || dragging[0]) return;
            holding[0] = false;
            button.setPressed(false);
            holdAction.run();
        };

        button.setOnTouchListener((v, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    holding[0] = true;
                    dragging[0] = false;
                    start[0] = event.getX();
                    start[1] = event.getY();
                    pressedAt[0] = SystemClock.uptimeMillis();
                    v.setPressed(true);
                    v.postDelayed(twoSecondHold, 2000L);
                    return true;
                case MotionEvent.ACTION_MOVE:
                    float dx = event.getX() - start[0];
                    float dy = event.getY() - start[1];
                    boolean moved = dx * dx + dy * dy > slop * slop;
                    if (draggable && moved && !dragging[0]
                            && SystemClock.uptimeMillis() - pressedAt[0] >= 350L) {
                        holding[0] = false;
                        dragging[0] = true;
                        v.removeCallbacks(twoSecondHold);
                        v.setPressed(false);
                        v.setAlpha(.45f);
                        ClipData data = ClipData.newPlainText("PRODUCT_ID", String.valueOf(v.getTag()));
                        v.startDragAndDrop(data, new View.DragShadowBuilder(v), v, 0);
                    }
                    return true;
                case MotionEvent.ACTION_UP:
                    v.removeCallbacks(twoSecondHold);
                    v.setPressed(false);
                    if (holding[0] && !dragging[0]) v.performClick();
                    holding[0] = false;
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    v.removeCallbacks(twoSecondHold);
                    v.setPressed(false);
                    holding[0] = false;
                    if (!dragging[0]) v.setAlpha(1f);
                    return true;
                default:
                    return true;
            }
        });
    }

    private void enableProductDrop(LinearLayout list, boolean t1) {
        list.setOnDragListener((target, event) -> {
            View dragged = event.getLocalState() instanceof View ? (View) event.getLocalState() : null;
            if (dragged == null) return false;
            switch (event.getAction()) {
                case DragEvent.ACTION_DRAG_STARTED:
                    return dragged.getParent() == list;
                case DragEvent.ACTION_DRAG_LOCATION:
                    int current = list.indexOfChild(dragged);
                    int desired = list.getChildCount();
                    for (int i = 0; i < list.getChildCount(); i++) {
                        View child = list.getChildAt(i);
                        if (child == dragged) continue;
                        if (event.getY() < child.getTop() + child.getHeight() / 2f) {
                            desired = i;
                            break;
                        }
                    }
                    if (desired != current && current >= 0) {
                        if (desired > current) desired--;
                        list.removeView(dragged);
                        desired = Math.max(0, Math.min(desired, list.getChildCount()));
                        list.addView(dragged, desired);
                    }
                    return true;
                case DragEvent.ACTION_DROP:
                    persistProductOrder(list, t1);
                    return true;
                case DragEvent.ACTION_DRAG_ENDED:
                    dragged.setAlpha(1f);
                    return true;
                default:
                    return true;
            }
        });
    }

    private void persistProductOrder(LinearLayout list, boolean t1) {
        List<String> ids = new ArrayList<>();
        for (int i = 0; i < list.getChildCount(); i++) {
            Object tag = list.getChildAt(i).getTag();
            if (tag != null) ids.add(String.valueOf(tag));
        }
        if (t1) catalog.reorderT1(ids);
        else catalog.reorderT2(ids);
        toast("ORDEN GUARDADO.");
    }

    private void showT2Editor(CatalogStore.T2Item product) {
        currentBackAction = () -> showT2Products(catalog.getT2());
        boolean isNew = product == null;
        LinearLayout content = screen(isNew ? "T2 · Código nuevo" : "T2 · " + product.name);
        content.addView(body(isNew
                ? "Escribe los valores. El tercer campo admite de 1 a 4 dígitos sin contar el punto decimal. El resultado se convertirá a cinco cifras y se añadirá el verificador."
                : "El primer y segundo campo deben conservar sus cifras. El tercer campo admite de 1 a 4 dígitos sin contar el punto decimal."));

        EditText name = textField(isNew ? "" : product.name);
        name.setHint("NOMBRE DEL PRODUCTO");
        EditText first = numericField("Primer campo · código de 7 dígitos", isNew ? "" : product.productCode);
        EditText second = decimalField("Segundo campo", isNew ? "" : product.quantity);
        EditText third = decimalField("Tercer campo", isNew ? "" : product.unitPrice);
        content.addView(name);
        content.addView(first);
        content.addView(second);
        content.addView(third);

        Button reset = secondaryButton("Restablecer valores originales");
        reset.setOnClickListener(v -> {
            CatalogStore.T2Item original = isNew ? null : catalog.getOriginalT2(product.id);
            CatalogStore.T2Item values = original != null ? original : product;
            name.setText(values == null ? "" : values.name);
            first.setText(values == null ? "" : values.productCode);
            second.setText(values == null ? "" : values.quantity);
            third.setText(values == null ? "" : values.unitPrice);
            toast(original != null ? "Valores originales recuperados." : "Campos restablecidos.");
        });
        content.addView(reset);

        Button save = primaryButton("Guardar y generar");
        save.setOnClickListener(v -> {
            String productName = requireName(name.getText().toString());
            if (productName == null) return;
            String d = first.getText().toString().trim();
            String b = second.getText().toString().trim();
            String c = third.getText().toString().trim();
            try {
                FormulaEngine.T2Result result = FormulaEngine.calculateT2(b, c, d);
                if (!isNew) {
                    requireSameDigitCount(b, product.quantity, "Segundo campo");
                    requireSameDigitCount(d, product.productCode, "Primer campo");
                }
                String id = isNew ? catalog.newId("t2") : product.id;
                CatalogStore.T2Item savedProduct = new CatalogStore.T2Item(id, productName, b, c, d);
                catalog.saveT2(savedProduct);
                showCodeReview(productName, result.finalCode, BarcodeKind.EAN13, Origin.T2, true,
                        () -> showT2Editor(savedProduct));
            } catch (IllegalArgumentException error) {
                showAlert("Revisa las cifras", error.getMessage());
            }
        });
        content.addView(save);

        Button back = secondaryButton("Volver");
        back.setOnClickListener(v -> showT2Products(catalog.getT2()));
        content.addView(back);
        setScreen(content);
    }

    private void showCodeReview(String productName, String finalCode, BarcodeKind kind,
                                Origin origin, boolean saved, Runnable editAction) {
        currentBackAction = () -> {
            if (origin == Origin.T1) showT1Products(catalog.getT1());
            else if (origin == Origin.T2) showT2Products(catalog.getT2());
            else showHome();
        };
        LinearLayout content = screen("Revisar " + kind.label);
        content.addView(body(saved
                ? "Los datos se guardaron en el teléfono."
                : "Lectura correcta. Se conservará el formato detectado: " + kind.label + "."));

        EditText code = textField(finalCode);
        code.setEnabled(false);
        code.setTextColor(Color.rgb(28, 32, 35));
        code.setTextSize(16f);
        code.setGravity(Gravity.CENTER);
        content.addView(code);

        Button ok = primaryButton("Generar imagen");
        ok.setOnClickListener(v -> showBarcode(productName, finalCode, kind, origin, editAction));
        content.addView(ok);

        Button back = secondaryButton(origin == Origin.HOME ? "Inicio" : "Volver");
        back.setOnClickListener(v -> {
            if (origin == Origin.T1) showT1Products(catalog.getT1());
            else if (origin == Origin.T2) showT2Products(catalog.getT2());
            else showHome();
        });
        content.addView(back);
        setScreen(content);
    }

    private void showBarcode(String productName, String payload, BarcodeKind kind, Origin origin,
                             Runnable editAction) {
        currentBackAction = editAction != null ? editAction : this::showHome;
        Bitmap bitmap;
        try {
            bitmap = renderBarcode(payload, kind, origin == Origin.T1);
        } catch (Exception error) {
            showAlert("No se pudo generar", message(error));
            return;
        }

        LinearLayout content = screen(kind.label);
        TextView verified = body("Verificación correcta: la imagen representa exactamente " + payload + ".");
        verified.setTextColor(Color.rgb(40, 105, 64));
        content.addView(verified);

        ImageView image = new ImageView(this);
        image.setImageBitmap(bitmap);
        image.setAdjustViewBounds(true);
        image.setBackgroundColor(Color.WHITE);
        image.setPadding(dp(8), dp(12), dp(8), dp(12));
        content.addView(image, matchWrap());

        EditText name = textField("");
        name.setHint(origin == Origin.HOME ? "NOMBRE DEL PRODUCTO" : "NOMBRE DEL ARCHIVO");
        content.addView(name);
        final EditText catalogWeight = origin == Origin.HOME
                ? addWeightField(content, "")
                : null;

        Button save = primaryButton("Guardar en galería");
        Button view = secondaryButton("Ver en galería");
        Button share = accentButton("Compartir imagen");
        view.setEnabled(false);
        share.setEnabled(false);
        save.setOnClickListener(v -> {
            String requested = sanitizeFilename(name.getText().toString());
            if (requested.isEmpty()) {
                showAlert("Falta el nombre", "Escribe el nombre de la imagen.");
                return;
            }
            save.setEnabled(false);
            runAsync(() -> saveToGallery(bitmap, requested), uri -> {
                lastSavedImage = uri;
                view.setEnabled(true);
                share.setEnabled(true);
                save.setText("GUARDADO");
                toast("Imagen guardada en Pictures/COD.");
            });
        });
        content.addView(save);
        view.setOnClickListener(v -> openLastImage());
        content.addView(view);
        share.setOnClickListener(v -> shareLastImage());
        content.addView(share);

        Button print = accentButton("Imprimir en NIMBOT");
        print.setOnClickListener(v -> requestNiimbotAutomation(bitmap, print));
        content.addView(print);

        if (editAction != null) {
            Button cancel = secondaryButton("Cancelar");
            cancel.setOnClickListener(v -> editAction.run());
            content.addView(cancel);
        }

        if (origin == Origin.HOME) {
            Button addToCatalog = primaryButton("Agregar al catálogo");
            addToCatalog.setOnClickListener(v -> {
                String enteredName = requireName(name.getText().toString());
                if (enteredName == null) return;
                String enteredWeight = catalogWeight.getText().toString().trim();
                CatalogStore.ScannedItem item = new CatalogStore.ScannedItem(
                        catalog.newId("scan"), enteredName, payload, kind.name(), enteredWeight);
                catalog.saveScanned(item);
                addToCatalog.setEnabled(false);
                addToCatalog.setText("AGREGADO AL CATÁLOGO");
                toast("PRODUCTO AGREGADO AL CATÁLOGO.");
            });
            content.addView(addToCatalog);
        }

        Button home = secondaryButton("Inicio");
        home.setOnClickListener(v -> showHome());
        content.addView(home);
        setScreen(content);
    }

    private void showScannedCatalog() {
        currentBackAction = this::showHome;
        LinearLayout content = screen("Catálogo");
        List<CatalogStore.ScannedItem> items = catalog.getScanned();
        if (items.isEmpty()) {
            content.addView(body("Todavía no hay productos. Escanea un código, genera su PNG y usa Agregar al catálogo."));
        } else {
            for (CatalogStore.ScannedItem item : items) {
                String label = item.weight.isEmpty()
                        ? item.name
                        : item.name + " · " + item.weight + " KG";
                Button product = primaryButton(label);
                product.setTag(item.id);
                bindProductButton(product,
                        () -> showScannedProduct(item),
                        () -> confirmMoveToTrash(item.name,
                                () -> catalog.moveScannedToTrash(item.id),
                                this::showScannedCatalog),
                        false);
                content.addView(product);
            }
        }
        Button home = secondaryButton("Inicio");
        home.setOnClickListener(v -> showHome());
        content.addView(home);
        setScreen(content);
    }

    private void showTrash() {
        currentBackAction = this::showHome;
        LinearLayout content = screen("Papelera");
        List<CatalogStore.TrashItem> items = catalog.getTrash();
        if (items.isEmpty()) {
            content.addView(body("LA PAPELERA ESTÁ VACÍA."));
        } else {
            content.addView(body("MANTÉN PRESIONADO UN PRODUCTO DURANTE DOS SEGUNDOS PARA RESTABLECERLO O ELIMINARLO DEFINITIVAMENTE."));
            for (CatalogStore.TrashItem item : items) {
                Button product = primaryButton(item.name + " · " + item.section);
                product.setTag(item.trashId);
                bindProductButton(product,
                        () -> toast("MANTÉN PRESIONADO DOS SEGUNDOS."),
                        () -> confirmTrashAction(item),
                        false);
                content.addView(product);
            }
        }
        Button home = secondaryButton("Inicio");
        home.setOnClickListener(v -> showHome());
        content.addView(home);
        setScreen(content);
    }

    private void confirmMoveToTrash(String productName, Runnable deleteAction, Runnable refreshAction) {
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("ELIMINAR PRODUCTO?")
                .setMessage(upper(productName))
                .setNegativeButton("NO", null)
                .setPositiveButton("SÍ", (ignored, which) -> {
                    deleteAction.run();
                    toast("PRODUCTO ENVIADO A LA PAPELERA.");
                    refreshAction.run();
                })
                .create();
        dialog.setCanceledOnTouchOutside(true);
        dialog.show();
    }

    private void confirmTrashAction(CatalogStore.TrashItem item) {
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("RESTABLECER")
                .setMessage(upper(item.name + " · " + item.section))
                .setPositiveButton("SÍ", (ignored, which) -> {
                    catalog.restoreTrash(item.trashId);
                    toast("PRODUCTO RESTABLECIDO.");
                    showTrash();
                })
                .setNegativeButton("ELIMINAR", (ignored, which) -> {
                    catalog.deleteTrashForever(item.trashId);
                    toast("PRODUCTO ELIMINADO DEFINITIVAMENTE.");
                    showTrash();
                })
                .create();
        dialog.setCanceledOnTouchOutside(true);
        dialog.show();
    }

    private void showScannedProduct(CatalogStore.ScannedItem item) {
        currentBackAction = this::showScannedCatalog;
        final BarcodeKind kind;
        final Bitmap bitmap;
        try {
            kind = BarcodeKind.valueOf(item.kind);
            bitmap = renderBarcode(item.payload, kind, false);
        } catch (Exception error) {
            showAlert("No se pudo abrir el producto", message(error));
            return;
        }

        LinearLayout content = screen("Catálogo");
        ImageView image = new ImageView(this);
        image.setImageBitmap(bitmap);
        image.setAdjustViewBounds(true);
        image.setBackgroundColor(Color.WHITE);
        image.setPadding(dp(8), dp(12), dp(8), dp(12));
        content.addView(image, matchWrap());

        EditText productName = textField(item.name);
        productName.setEnabled(false);
        productName.setTextColor(Color.rgb(28, 32, 35));
        content.addView(productName);

        EditText weight = addWeightField(content, item.weight);

        Button saveOnly = primaryButton("Guardar");
        saveOnly.setOnClickListener(v -> {
            String weightValue = weight.getText().toString().trim();
            if (weightValue.isEmpty()) {
                showAlert("Falta el peso", "Escribe el peso antes de guardar.");
                return;
            }
            CatalogStore.ScannedItem updated = new CatalogStore.ScannedItem(
                    item.id, item.name, item.payload, item.kind, weightValue);
            catalog.saveScanned(updated);
            saveOnly.setText("GUARDADO");
            toast("CAMBIOS GUARDADOS EN EL CATÁLOGO.");
        });
        content.addView(saveOnly);

        Button saveAndPrint = accentButton("Guardar e imprimir");
        saveAndPrint.setOnClickListener(v -> {
            String weightValue = weight.getText().toString().trim();
            if (weightValue.isEmpty()) {
                showAlert("Falta el peso", "Escribe el peso antes de guardar e imprimir.");
                return;
            }
            CatalogStore.ScannedItem updated = new CatalogStore.ScannedItem(
                    item.id, item.name, item.payload, item.kind, weightValue);
            catalog.saveScanned(updated);
            String fileName = sanitizeFilename(item.name + "_" + weightValue + "KG_" + System.currentTimeMillis());
            requestNiimbotAutomation(bitmap, saveAndPrint, fileName);
        });
        content.addView(saveAndPrint);

        Button home = secondaryButton("Inicio");
        home.setOnClickListener(v -> showHome());
        content.addView(home);
        setScreen(content);
    }

    private Bitmap renderBarcode(String payload, BarcodeKind kind, boolean t1Code128) throws Exception {
        if (kind == BarcodeKind.EAN13) {
            Ean13Codec.validate(payload);
            return Ean13Renderer.render(payload);
        }
        if (kind == BarcodeKind.CODE128 && t1Code128) {
            Code128Codec.Encoded encoded = Code128Codec.encodeDigits(payload);
            String verified = Code128Codec.decodeAndValidate(encoded.symbols);
            if (!payload.equals(verified)) throw new IllegalStateException("El contenido verificado no coincide.");
            return BarcodeRenderer.render(payload);
        }
        return ZxingBarcodeRenderer.render(kind, payload);
    }

    private void requestNiimbotAutomation(Bitmap bitmap, Button button) {
        requestNiimbotAutomation(bitmap, button, "COD_NIIMBOT_" + System.currentTimeMillis());
    }

    private void requestNiimbotAutomation(Bitmap bitmap, Button button, String automaticName) {
        if (getPackageManager().getLaunchIntentForPackage(NiimbotAutomationService.NIIMBOT_PACKAGE) == null) {
            showAlert("NIMBOT no está instalada", "Instala o habilita la aplicación oficial NIMBOT para continuar.");
            return;
        }
        if (!isAutomationServiceEnabled()) {
            new AlertDialog.Builder(this)
                    .setTitle("ACTIVA LA AUTOMATIZACIÓN")
                    .setMessage("ANDROID REQUIERE ACTIVAR UNA VEZ EL SERVICIO “COD · AUTOMATIZACIÓN NIMBOT”. " +
                            "EN ACCESIBILIDAD, SELECCIÓNALO Y PERMITE SU USO. DESPUÉS VUELVE A COD Y PULSA NUEVAMENTE IMPRIMIR.")
                    .setNegativeButton("CANCELAR", null)
                    .setPositiveButton("ABRIR ACCESIBILIDAD", (dialog, which) -> {
                        try {
                            startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
                        } catch (Exception error) {
                            showAlert("No se pudieron abrir los ajustes", message(error));
                        }
                    })
                    .show();
            return;
        }

        final String original = button.getText().toString();
        button.setEnabled(false);
        button.setText("PREPARANDO PNG PARA NIMBOT…");
        runAsync(() -> saveToGallery(bitmap, automaticName), uri -> {
            lastSavedImage = uri;
            NiimbotAutomationService.arm(this);
            Intent launch = getPackageManager().getLaunchIntentForPackage(NiimbotAutomationService.NIIMBOT_PACKAGE);
            if (launch == null) {
                NiimbotAutomationService.cancel(this);
                button.setText(original);
                button.setEnabled(true);
                showAlert("No se pudo abrir NIMBOT", "La aplicación oficial NIMBOT no está disponible.");
                return;
            }
            button.setText(original);
            button.setEnabled(true);
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(launch);
        });
    }

    private boolean isAutomationServiceEnabled() {
        String expected = new ComponentName(this, NiimbotAutomationService.class).flattenToString();
        String enabled = Settings.Secure.getString(getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        if (enabled == null || enabled.isEmpty()) return false;
        for (String component : enabled.split(":")) {
            if (expected.equalsIgnoreCase(component)) return true;
        }
        return false;
    }

    private void scanBarcode() {
        if (scanner == null) {
            showAlert("Escáner no disponible", "El escáner no está disponible en este dispositivo.");
            return;
        }
        scanner.startScan()
                .addOnSuccessListener(barcode -> {
                    String value = barcode.getRawValue();
                    BarcodeKind kind = kindFromFormat(barcode.getFormat());
                    if (value == null || value.isEmpty() || kind == null) {
                        showAlert("Formato no compatible", "No se pudo reconocer un formato admitido.");
                        return;
                    }
                    try {
                        if (kind == BarcodeKind.EAN13) Ean13Codec.validate(value);
                        else ZxingBarcodeRenderer.render(kind, value);
                        continueScannedCode(kind, value);
                    } catch (Exception error) {
                        showAlert("Código no válido", message(error));
                    }
                })
                .addOnCanceledListener(() -> toast("Escaneo cancelado."))
                .addOnFailureListener(error -> showAlert("No se pudo escanear", message(error)));
    }

    private void continueScannedCode(BarcodeKind kind, String value) {
        CatalogStore.ScannedItem existing = catalog.findScannedByPayload(value);
        if (existing == null) {
            showCodeReview(kind.label + " escaneado", value, kind, Origin.HOME, false, null);
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("CÓDIGO YA REGISTRADO")
                .setMessage("ESTE CÓDIGO YA EXISTE EN EL CATÁLOGO COMO “" + upper(existing.name) +
                        "”. ¿DESEAS REEMPLAZARLO?")
                .setNegativeButton("NO", (dialog, which) ->
                        toast("SE CONSERVÓ EL PRODUCTO EXISTENTE."))
                .setPositiveButton("SÍ", (dialog, which) -> {
                    catalog.deleteScanned(existing.id);
                    showCodeReview(kind.label + " escaneado", value, kind, Origin.HOME, false, null);
                })
                .show();
    }

    private BarcodeKind kindFromFormat(int format) {
        if (format == Barcode.FORMAT_EAN_13) return BarcodeKind.EAN13;
        if (format == Barcode.FORMAT_EAN_8) return BarcodeKind.EAN8;
        if (format == Barcode.FORMAT_UPC_A) return BarcodeKind.UPCA;
        if (format == Barcode.FORMAT_UPC_E) return BarcodeKind.UPCE;
        if (format == Barcode.FORMAT_CODE_128) return BarcodeKind.CODE128;
        return null;
    }

    private void confirmRestore() {
        new AlertDialog.Builder(this)
                .setTitle("RESTAURAR CATÁLOGO")
                .setMessage("SE REEMPLAZARÁN LOS CAMBIOS LOCALES POR LOS PRODUCTOS ORIGINALES. ¿CONTINUAR?")
                .setNegativeButton("CANCELAR", null)
                .setPositiveButton("RESTAURAR", (dialog, which) -> {
                    catalog.resetDefaults();
                    toast("Catálogo original restaurado.");
                    showHome();
                })
                .show();
    }

    private Uri saveToGallery(Bitmap bitmap, String requestedName) throws Exception {
        String fileName = requestedName.toLowerCase().endsWith(".png") ? requestedName : requestedName + ".png";
        ContentValues values = new ContentValues();
        values.put(MediaStore.Images.Media.DISPLAY_NAME, fileName);
        values.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
        values.put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/COD");
        values.put(MediaStore.Images.Media.IS_PENDING, 1);
        Uri uri = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
        if (uri == null) throw new IllegalStateException("No se pudo crear la imagen en la galería.");
        try {
            try (OutputStream out = getContentResolver().openOutputStream(uri, "w")) {
                if (out == null || !bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                    throw new IllegalStateException("No se pudo guardar el PNG.");
                }
            }
            ContentValues ready = new ContentValues();
            ready.put(MediaStore.Images.Media.IS_PENDING, 0);
            getContentResolver().update(uri, ready, null, null);
            return uri;
        } catch (Exception error) {
            getContentResolver().delete(uri, null, null);
            throw error;
        }
    }

    private void openLastImage() {
        if (lastSavedImage == null) return;
        Intent intent = new Intent(Intent.ACTION_VIEW);
        intent.setDataAndType(lastSavedImage, "image/png");
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            startActivity(intent);
        } catch (Exception error) {
            showAlert("No se pudo abrir", "No se encontró una aplicación para abrir la imagen.");
        }
    }

    private void shareLastImage() {
        if (lastSavedImage == null) return;
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("image/png");
        intent.putExtra(Intent.EXTRA_STREAM, lastSavedImage);
        intent.setClipData(ClipData.newRawUri("Código generado por COD", lastSavedImage));
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            List<ResolveInfo> targets = getPackageManager().queryIntentActivities(intent, 0);
            for (ResolveInfo target : targets) {
                grantUriPermission(target.activityInfo.packageName, lastSavedImage,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION);
            }
            startActivity(Intent.createChooser(intent, "COMPARTIR CÓDIGO"));
        } catch (Exception error) {
            showAlert("No se pudo compartir", "No se encontró una aplicación compatible.");
        }
    }

    private <T> void runAsync(Callable<T> task, Consumer<T> success) {
        background.execute(() -> {
            try {
                T result = task.call();
                main.post(() -> success.accept(result));
            } catch (Exception error) {
                main.post(() -> showAlert("Ocurrió un error", message(error)));
            }
        });
    }

    private LinearLayout screen(String title) {
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(20), dp(24), dp(20), dp(32));
        content.setBackgroundColor(Color.rgb(236, 239, 241));

        TextView heading = new TextView(this);
        heading.setText(upper(title));
        heading.setTextSize(22f);
        heading.setTypeface(Typeface.DEFAULT_BOLD);
        heading.setTextColor(Color.rgb(91, 31, 39));
        heading.setGravity(Gravity.CENTER_HORIZONTAL);
        heading.setPadding(0, 0, 0, dp(18));
        content.addView(heading, matchWrap());
        return content;
    }

    private void setScreen(LinearLayout content) {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(Color.rgb(236, 239, 241));
        scroll.addView(content, matchWrap());
        setContentView(scroll);
    }

    private TextView body(String text) {
        TextView view = new TextView(this);
        view.setText(upper(text));
        view.setTextSize(14f);
        view.setTextColor(Color.rgb(36, 42, 46));
        view.setLineSpacing(0f, 1.15f);
        view.setPadding(0, 0, 0, dp(14));
        return view;
    }

    private EditText addWeightField(LinearLayout content, String value) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setClipChildren(false);
        row.setMinimumHeight(dp(52));

        EditText weight = decimalField("Peso", value);
        weight.setHintTextColor(Color.rgb(155, 160, 163));
        weight.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) weight.setHint("");
            else if (weight.getText().toString().trim().isEmpty()) weight.setHint("PESO");
        });
        LinearLayout.LayoutParams weightParams = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        weightParams.setMargins(0, 0, dp(10), 0);
        weight.setLayoutParams(weightParams);
        row.addView(weight);

        TextView kg = new TextView(this);
        kg.setText("KG");
        kg.setTextSize(14f);
        kg.setTextColor(Color.rgb(36, 42, 46));
        kg.setTypeface(Typeface.DEFAULT_BOLD);
        kg.setGravity(Gravity.CENTER);
        kg.setPadding(dp(8), 0, 0, 0);
        row.addView(kg, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout.LayoutParams rowParams = matchWrap();
        rowParams.setMargins(0, 0, 0, dp(12));
        content.addView(row, rowParams);
        return weight;
    }

    private EditText numericField(String hint, String value) {
        EditText field = textField(value);
        field.setHint(upper(hint));
        field.setInputType(InputType.TYPE_CLASS_NUMBER);
        return field;
    }

    private EditText decimalField(String hint, String value) {
        EditText field = textField(value);
        field.setHint(upper(hint));
        field.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        return field;
    }

    private EditText textField(String value) {
        EditText field = new EditText(this);
        field.setText(upper(value));
        field.setAllCaps(true);
        field.setTextSize(16f);
        field.setTextColor(Color.rgb(28, 32, 35));
        field.setHintTextColor(Color.rgb(105, 112, 117));
        field.setSingleLine(true);
        field.setBackgroundResource(R.drawable.field_metal);
        field.setPadding(dp(15), dp(11), dp(15), dp(11));
        LinearLayout.LayoutParams params = matchWrap();
        params.setMargins(0, 0, 0, dp(12));
        field.setLayoutParams(params);
        return field;
    }

    private Button primaryButton(String text) {
        return styledButton(text, R.drawable.button_primary, Color.WHITE);
    }

    private Button secondaryButton(String text) {
        return styledButton(text, R.drawable.button_secondary, Color.rgb(35, 41, 45));
    }

    private Button accentButton(String text) {
        return styledButton(text, R.drawable.button_accent, Color.WHITE);
    }

    private Button styledButton(String text, int background, int textColor) {
        Button button = new Button(this);
        button.setText(upper(text));
        button.setTextSize(14f);
        button.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        button.setTextColor(textColor);
        button.setBackgroundResource(background);
        button.setAllCaps(true);
        button.setMinHeight(dp(48));
        button.setElevation(dp(3));
        LinearLayout.LayoutParams params = matchWrap();
        params.setMargins(0, dp(6), 0, dp(9));
        button.setLayoutParams(params);
        return button;
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private String requireName(String value) {
        String name = upper(value == null ? "" : value.trim());
        if (name.isEmpty()) {
            showAlert("Falta el nombre", "Escribe el nombre del producto.");
            return null;
        }
        return name;
    }

    private String sanitizeFilename(String value) {
        if (value == null) return "";
        return value.trim().replaceAll("[\\\\/:*?\"<>|]", "_");
    }

    private void requireSameDigitCount(String value, String original, String label) {
        int expected = digitCount(original);
        if (expected == 0) return;
        int actual = digitCount(value);
        if (actual != expected) {
            throw new IllegalArgumentException(label + " debe conservar " + expected + " cifras; contiene " + actual + ".");
        }
    }

    private int digitCount(String value) {
        int count = 0;
        if (value == null) return count;
        for (int i = 0; i < value.length(); i++) if (Character.isDigit(value.charAt(i))) count++;
        return count;
    }

    private String message(Exception error) {
        return error.getMessage() == null ? error.getClass().getSimpleName() : error.getMessage();
    }

    private String upper(String value) {
        return value == null ? "" : value.toUpperCase(Locale.ROOT);
    }

    private void showAlert(String title, String message) {
        new AlertDialog.Builder(this)
                .setTitle(upper(title))
                .setMessage(upper(message))
                .setPositiveButton("ACEPTAR", null)
                .show();
    }

    private void toast(String message) {
        Toast.makeText(this, upper(message), Toast.LENGTH_SHORT).show();
    }
}
