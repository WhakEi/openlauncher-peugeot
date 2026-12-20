package com.hcn.autocan.hiworld.gm.air;

/* JADX INFO: loaded from: classes.dex */
public interface IAir {
    void AC(int i);

    void ACMax(int i);

    void BigAuto(int i);

    void GlassFrontGlass(int i);

    void HI(int i);

    void LOW(int i);

    void LockRear(int i);

    void MirrorBackGlass(int i);

    void SmallAuto(int i);

    void Sync(int i);

    void airDisplay(int i);

    void airPower(int i);

    void autoDisFog(int i);

    void autoMode(int i);

    void autoUpperVent(int i);

    void cycleMode(int i);

    void dual(int i);

    void flow(int i);

    void frontDisFog(int i);

    void frontWinHeatSp(int i);

    int getACFlag();

    int getACMax();

    int getAirAOS();

    int getAirBag();

    int getAirDisplay();

    int getAirQuality();

    int getAutoDisFog();

    int getAutoLevel();

    int getAutoMode();

    int getAutoSwing();

    int getAutoUpperVent();

    int getBeep();

    int getBigAutoFlag();

    int getChargeLevel();

    int getComfort();

    int getCool();

    int getCycleMode();

    int getDual();

    int getEcon();

    int getFast();

    int getFilter();

    int getFlow();

    int getFollower();

    int getFrontDisFog();

    int getFrontSeatBlower();

    int getFrontWindHeatSp();

    int getGCleanStatus();

    int getGlassFrontFlag();

    int getHIFlag();

    int getHeat();

    int getHeatSteer();

    int getInfo();

    int getInnerCycle();

    int[] getInvisibleID();

    int[] getInvisibleID_REAR();

    int getIon();

    int getLOWFlag();

    int getLeftChairHeat();

    int getLeftChairWind();

    int getLeftMassage();

    int getLeftTempLevel();

    String getLeftTempNum();

    int getLeftWaist();

    int getLockRear();

    int getManual();

    int getManualStatus();

    int getMaxFront();

    int getMirrorBackFlag();

    int getNanoe();

    int getNomal();

    int getOuterCycle();

    int getPTC();

    int getPowerFlag();

    int getRear();

    int getRearDisFog();

    int getRearLock();

    int getRefrigeration();

    int getRest();

    int getRightChairHeat();

    int getRightChairWind();

    int getRightMassage();

    int getRightTempLevel();

    String getRightTempNum();

    int getRightWaist();

    int getSmallAutoFlag();

    int getSoft();

    int getSteerChairHeat();

    int getSyncFlag();

    int getTemp();

    int getUVC();

    int getUnit();

    int[] getVisibleID();

    int[] getVisibleID_REAR();

    int getWindIce();

    int getWindIntensity();

    int getWindLevMax();

    int getWindMode();

    int getWindModeRight();

    int getWind_level();

    int getZone();

    void leftChairHeat(int i);

    void leftChairWind(int i);

    void leftMassage(int i);

    void leftWaist(int i);

    void maxFront(int i);

    void rear(int i);

    void rearDisFog(int i);

    void rightChairHeat(int i);

    void rightChairWind(int i);

    void rightMassage(int i);

    void rightWaist(int i);

    void setAirAOS(int i);

    void setAirBag(int i);

    void setAirQuality(int i);

    void setAutoLevel(int i);

    void setAutoSwing(int i);

    void setChargeLevel(int i);

    void setComfort(int i);

    void setCool(int i);

    void setEcon(int i);

    void setEnergyConsume(int i);

    void setFast(int i);

    void setFilter(int i);

    void setFollower(int i);

    void setFrontSeatBlower(int i);

    void setGCleanStatus(int i);

    void setHeat(int i);

    void setHeatSteer(int i);

    void setInfo(int i);

    void setInnerCycle(int i);

    void setInvisibleID(int[] iArr);

    void setInvisibleID_REAR(int[] iArr);

    void setIon(int i);

    void setLeftTemp(String str);

    void setLeftTempLevel(int i);

    void setManual(int i);

    void setManualStatus(int i);

    void setNanoe(int i);

    void setNomal(int i);

    void setOuterCycle(int i);

    void setPTC(int i);

    void setRearLock(int i);

    void setRest(int i);

    void setRightTemp(String str);

    void setRightTempLevel(int i);

    void setSoft(int i);

    void setTemp(int i);

    void setUVC(int i);

    void setUnit(int i);

    void setVisibleID(int[] iArr);

    void setVisibleID_REAR(int[] iArr);

    void setWindIce(int i);

    void setWindIntensity(int i);

    void setWindModeRight(int i);

    void setZone(int i);

    void steerChairHeat(int i);

    void windLevel(int i);

    void windLevelMax(int i);

    void windMode(int i);
}
