package org.brixcms.web.admin.res;

import org.apache.wicket.Component;
import org.apache.wicket.behavior.Behavior;
import org.apache.wicket.markup.head.CssHeaderItem;
import org.apache.wicket.markup.head.IHeaderResponse;
import org.apache.wicket.markup.head.JavaScriptHeaderItem;
import org.apache.wicket.request.resource.CssResourceReference;
import org.apache.wicket.request.resource.JavaScriptResourceReference;
import org.apache.wicket.request.resource.PackageResourceReference;
import org.apache.wicket.request.resource.ResourceReference;

@SuppressWarnings("serial")
public class AdminPanelResources extends Behavior {

    private static final ResourceReference CSS_BOOTSTRAP = new CssResourceReference(AdminPanelResources.class, "bootstrap.css");
    private static final ResourceReference CSS = new CssResourceReference(AdminPanelResources.class, "style.css");
    private static final ResourceReference GRID_EDIT_KEYS_JS = new JavaScriptResourceReference(AdminPanelResources.class, "grid-edit-keys.js");
    public static final PackageResourceReference LOGO = new PackageResourceReference(AdminPanelResources.class, "brix-logo.png");
    public static final Behavior GRID_EDIT_KEYS = new Behavior() {
        @Override
        public void renderHead(Component component, IHeaderResponse response) {
            response.render(JavaScriptHeaderItem.forReference(GRID_EDIT_KEYS_JS));
        }
    };

    @Override
    public void renderHead(Component component, IHeaderResponse response) {
        response.render(CssHeaderItem.forReference(CSS_BOOTSTRAP));
        response.render(CssHeaderItem.forReference(CSS));
    }

}
