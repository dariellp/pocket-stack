package pocket;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

/** Loaded only by Mod Menu's optional Fabric entry point. */
public final class PocketMenu implements ModMenuApi {
    @Override
    public ConfigScreenFactory<OptionsPage> getModConfigScreenFactory() {
        return OptionsPage::new;
    }
}
