package com.danrus.pas.impl.lol;

import com.danrus.pas.api.info.NameInfo;
import com.danrus.pas.utils.mc.Id;
import net.minecraft.resources.Identifier;

import java.util.Optional;

public interface LolMemeManager {
    Identifier FILE_LOCATION = Id.pas("memes.json");

    Optional<NameInfo> getMeme(String rename);
}
