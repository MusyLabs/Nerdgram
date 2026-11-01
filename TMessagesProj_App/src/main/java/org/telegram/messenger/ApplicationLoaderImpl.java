package org.telegram.messenger;

// Nerdgram: onGetApplicationId override removed — upstream 13.1.1's ApplicationLoader
// has no such method; ApplicationLoader.getApplicationId() already returns
// BuildConfig.APPLICATION_ID (ir.pouyatx.nerdgram) directly.
public class ApplicationLoaderImpl extends ApplicationLoader {
}
