private ValueCallback<Uri[]> filePathCallback;
private Uri cameraImageUri;

private final ActivityResultLauncher<Intent> fileChooserLauncher =
    registerForActivityResult(
        new ActivityResultContracts.StartActivityForResult(),
        result -> {
            if (filePathCallback == null) return;

            Uri[] results = null;
            if (result.getResultCode() == Activity.RESULT_OK) {
                Intent data = result.getData();
                if (data != null && data.getClipData() != null) {
                    int count = data.getClipData().getItemCount();
                    results = new Uri[count];
                    for (int i = 0; i < count; i++) {
                        results[i] = data.getClipData().getItemAt(i).getUri();
                    }
                } else if (data != null && data.getData() != null) {
                    results = new Uri[]{data.getData()};
                } else if (cameraImageUri != null) {
                    results = new Uri[]{cameraImageUri};
                }
            }

            // Bắt buộc gọi onReceiveValue (kể cả null) để lần sau bấm lại không bị đơ
            filePathCallback.onReceiveValue(results);
            filePathCallback = null;
            cameraImageUri = null;
        }
    );

private Uri createCameraTempUri() throws IOException {
    File imagesDir = new File(getCacheDir(), "images");
    if (!imagesDir.exists()) {
        imagesDir.mkdirs();
    }
    File photoFile = File.createTempFile("QC_", ".jpg", imagesDir);
    return FileProvider.getUriForFile(
        this,
        getPackageName() + ".fileprovider",
        photoFile
    );
}
