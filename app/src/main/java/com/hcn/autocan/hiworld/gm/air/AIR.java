package com.hcn.autocan.hiworld.gm.air;

import android.os.Parcel;
import android.os.Parcelable;
import android.util.Log;
import com.hcn.autocan.hiworld.gm.setting.MyContants;

/* JADX INFO: loaded from: classes.dex */
public class AIR implements Parcelable, IAir {
    public static final Parcelable.Creator<AIR> CREATOR = new Parcelable.Creator<AIR>() { // from class: com.hcn.autocan.hiworld.gm.air.AIR.1
        /* JADX WARN: Can't rename method to resolve collision */
        @Override // android.os.Parcelable.Creator
        public AIR createFromParcel(Parcel in) {
            return new AIR(in);
        }

        /* JADX WARN: Can't rename method to resolve collision */
        @Override // android.os.Parcelable.Creator
        public AIR[] newArray(int size) {
            return new AIR[size];
        }
    };
    private int ACMax;
    private String TAG;
    private int acFlag;
    private int airBag;
    private int aos;
    private int aq;
    private int autoDisFog;
    private int autoDisfog;
    private int autoLevel;
    private int autoUpperVent;
    private int beep;
    private int bigAutoFlag;
    private int chargeLevel;
    private int comfort;
    private int cool;
    private int cycleMode;
    private int dual;
    private int econ;
    private int energyConsume;
    private int fast;
    private int filter;
    private int flow;
    private int follower;
    private int frontSeatBlower;
    private int gCleanStatus;
    private int glassFrontFlag;
    private int heat;
    private int heat_steer;
    private int hiFlag;
    private int info;
    private int innerCycle;
    private int[] invisibleID;
    private int[] invisibleID_REAR;
    private int ion;
    private int leftChairHeat;
    private int leftChairWind;
    private int leftTempLevel;
    private String leftTempNum;
    private float leftTempValue;
    private int lowFlag;
    private int mAutoMode;
    private int mAutoSwing;
    private int mDisplay;
    private int mFrontDisFog;
    private int mLeftMassge;
    private int mLeftWaist;
    private int mLock;
    private int mNanoe;
    private int mRightMassage;
    private int mRightWaist;
    private int manual;
    private int manualStatus;
    private int maxFront;
    private int mirrorBackFlag;
    private int nomal;
    private int outerCycle;
    private int powerFlag;
    private int ptc;
    private int rear;
    private int rearDisFog;
    private int rear_lock;
    private int refrigeration;
    private int rest;
    private int rightChairHeat;
    private int rightChairWind;
    private int rightTempLevel;
    private String rightTempNum;
    private float rightTempValue;
    private int smallAutoFlag;
    private int soft;
    private int steerChairHeat;
    private String str_unit;
    private int sync;
    private int temp;
    private int unit;
    private int uvc;
    private int[] visibleID;
    private int[] visibleID_REAR;
    private int winFrontHeatSp;
    private int windIce;
    private int windIntensity;
    private int windMax;
    private int windMode;
    private int windMode_right;
    private int wind_level;
    private int zone;

    public AIR() {
        this.TAG = MyContants.TAG + "AIR";
        this.windMax = 7;
        this.str_unit = " C";
        this.winFrontHeatSp = 0;
        this.heat_steer = 0;
        this.mLock = 0;
        this.rear_lock = 0;
        this.info = -1;
        this.filter = -1;
        this.mNanoe = 0;
        this.mAutoSwing = 0;
    }

    protected AIR(Parcel in) {
        this.TAG = MyContants.TAG + "AIR";
        this.windMax = 7;
        this.str_unit = " C";
        this.winFrontHeatSp = 0;
        this.heat_steer = 0;
        this.mLock = 0;
        this.rear_lock = 0;
        this.info = -1;
        this.filter = -1;
        this.mNanoe = 0;
        this.mAutoSwing = 0;
        this.TAG = in.readString();
        this.powerFlag = in.readInt();
        this.wind_level = in.readInt();
        this.windMode = in.readInt();
        this.windMode_right = in.readInt();
        this.bigAutoFlag = in.readInt();
        this.smallAutoFlag = in.readInt();
        this.acFlag = in.readInt();
        this.lowFlag = in.readInt();
        this.glassFrontFlag = in.readInt();
        this.mirrorBackFlag = in.readInt();
        this.hiFlag = in.readInt();
        this.cycleMode = in.readInt();
        this.windMax = in.readInt();
        this.leftTempNum = in.readString();
        this.rightTempNum = in.readString();
        this.unit = in.readInt();
        this.str_unit = in.readString();
        this.dual = in.readInt();
        this.flow = in.readInt();
        this.mFrontDisFog = in.readInt();
        this.mAutoMode = in.readInt();
        this.rear = in.readInt();
        this.mDisplay = in.readInt();
        this.sync = in.readInt();
        this.ACMax = in.readInt();
        this.invisibleID = in.createIntArray();
        this.visibleID = in.createIntArray();
        this.invisibleID_REAR = in.createIntArray();
        this.visibleID_REAR = in.createIntArray();
        this.maxFront = in.readInt();
        this.steerChairHeat = in.readInt();
        this.leftChairWind = in.readInt();
        this.rightChairWind = in.readInt();
        this.mLeftWaist = in.readInt();
        this.mRightWaist = in.readInt();
        this.mLeftMassge = in.readInt();
        this.mRightMassage = in.readInt();
        this.autoLevel = in.readInt();
        this.windIntensity = in.readInt();
        this.econ = in.readInt();
        this.ion = in.readInt();
        this.innerCycle = in.readInt();
        this.outerCycle = in.readInt();
        this.zone = in.readInt();
        this.winFrontHeatSp = in.readInt();
        this.heat_steer = in.readInt();
        this.mLock = in.readInt();
        this.rear_lock = in.readInt();
        this.info = in.readInt();
        this.filter = in.readInt();
        this.mNanoe = in.readInt();
        this.mAutoSwing = in.readInt();
        this.soft = in.readInt();
        this.nomal = in.readInt();
        this.fast = in.readInt();
        this.follower = in.readInt();
        this.rest = in.readInt();
        this.temp = in.readInt();
        this.aq = in.readInt();
        this.ptc = in.readInt();
        this.uvc = in.readInt();
        this.beep = in.readInt();
        this.heat = in.readInt();
        this.manual = in.readInt();
        this.autoDisfog = in.readInt();
        this.comfort = in.readInt();
        this.energyConsume = in.readInt();
        this.chargeLevel = in.readInt();
        this.cool = in.readInt();
        this.leftTempValue = in.readFloat();
        this.rightTempValue = in.readFloat();
        this.leftTempLevel = in.readInt();
        this.rightTempLevel = in.readInt();
        this.aos = in.readInt();
        this.airBag = in.readInt();
        this.rearDisFog = in.readInt();
        this.autoDisFog = in.readInt();
        this.autoUpperVent = in.readInt();
        this.leftChairHeat = in.readInt();
        this.rightChairHeat = in.readInt();
        this.windIce = in.readInt();
        this.refrigeration = in.readInt();
        this.frontSeatBlower = in.readInt();
        this.manualStatus = in.readInt();
        this.gCleanStatus = in.readInt();
    }

    @Override // android.os.Parcelable
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeString(this.TAG);
        dest.writeInt(this.powerFlag);
        dest.writeInt(this.wind_level);
        dest.writeInt(this.windMode);
        dest.writeInt(this.windMode_right);
        dest.writeInt(this.bigAutoFlag);
        dest.writeInt(this.smallAutoFlag);
        dest.writeInt(this.acFlag);
        dest.writeInt(this.lowFlag);
        dest.writeInt(this.glassFrontFlag);
        dest.writeInt(this.mirrorBackFlag);
        dest.writeInt(this.hiFlag);
        dest.writeInt(this.cycleMode);
        dest.writeInt(this.windMax);
        dest.writeString(this.leftTempNum);
        dest.writeString(this.rightTempNum);
        dest.writeInt(this.unit);
        dest.writeString(this.str_unit);
        dest.writeInt(this.dual);
        dest.writeInt(this.flow);
        dest.writeInt(this.mFrontDisFog);
        dest.writeInt(this.mAutoMode);
        dest.writeInt(this.rear);
        dest.writeInt(this.mDisplay);
        dest.writeInt(this.sync);
        dest.writeInt(this.ACMax);
        dest.writeIntArray(this.invisibleID);
        dest.writeIntArray(this.visibleID);
        dest.writeIntArray(this.invisibleID_REAR);
        dest.writeIntArray(this.visibleID_REAR);
        dest.writeInt(this.maxFront);
        dest.writeInt(this.steerChairHeat);
        dest.writeInt(this.leftChairWind);
        dest.writeInt(this.rightChairWind);
        dest.writeInt(this.mLeftWaist);
        dest.writeInt(this.mRightWaist);
        dest.writeInt(this.mLeftMassge);
        dest.writeInt(this.mRightMassage);
        dest.writeInt(this.autoLevel);
        dest.writeInt(this.windIntensity);
        dest.writeInt(this.econ);
        dest.writeInt(this.ion);
        dest.writeInt(this.innerCycle);
        dest.writeInt(this.outerCycle);
        dest.writeInt(this.zone);
        dest.writeInt(this.winFrontHeatSp);
        dest.writeInt(this.heat_steer);
        dest.writeInt(this.mLock);
        dest.writeInt(this.rear_lock);
        dest.writeInt(this.info);
        dest.writeInt(this.filter);
        dest.writeInt(this.mNanoe);
        dest.writeInt(this.mAutoSwing);
        dest.writeInt(this.soft);
        dest.writeInt(this.nomal);
        dest.writeInt(this.fast);
        dest.writeInt(this.follower);
        dest.writeInt(this.rest);
        dest.writeInt(this.temp);
        dest.writeInt(this.aq);
        dest.writeInt(this.ptc);
        dest.writeInt(this.uvc);
        dest.writeInt(this.beep);
        dest.writeInt(this.heat);
        dest.writeInt(this.manual);
        dest.writeInt(this.autoDisfog);
        dest.writeInt(this.comfort);
        dest.writeInt(this.energyConsume);
        dest.writeInt(this.chargeLevel);
        dest.writeInt(this.cool);
        dest.writeFloat(this.leftTempValue);
        dest.writeFloat(this.rightTempValue);
        dest.writeInt(this.leftTempLevel);
        dest.writeInt(this.rightTempLevel);
        dest.writeInt(this.aos);
        dest.writeInt(this.airBag);
        dest.writeInt(this.rearDisFog);
        dest.writeInt(this.autoDisFog);
        dest.writeInt(this.autoUpperVent);
        dest.writeInt(this.leftChairHeat);
        dest.writeInt(this.rightChairHeat);
        dest.writeInt(this.windIce);
        dest.writeInt(this.refrigeration);
        dest.writeInt(this.frontSeatBlower);
        dest.writeInt(this.manualStatus);
        dest.writeInt(this.gCleanStatus);
    }

    @Override // android.os.Parcelable
    public int describeContents() {
        return 0;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void airPower(int powerFlag) {
        this.powerFlag = powerFlag;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void windLevel(int wind_level) {
        Log.i(this.TAG, " wind_level=" + wind_level);
        this.wind_level = wind_level;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void windMode(int wind_mode) {
        Log.i(this.TAG, "wind mode " + wind_mode);
        this.windMode = wind_mode;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void BigAuto(int bigAutoFlag) {
        this.bigAutoFlag = bigAutoFlag;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void SmallAuto(int smallAutoFlag) {
        this.smallAutoFlag = smallAutoFlag;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void AC(int cFlag) {
        this.acFlag = cFlag;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void LOW(int lowFlag) {
        this.lowFlag = lowFlag;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void HI(int hiFlag) {
        this.hiFlag = hiFlag;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void GlassFrontGlass(int glassFrontFlag) {
        this.glassFrontFlag = glassFrontFlag;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void MirrorBackGlass(int mirrorBackFlag) {
        this.mirrorBackFlag = mirrorBackFlag;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void cycleMode(int cycle_mode) {
        this.cycleMode = cycle_mode;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void setLeftTemp(String leftTempNum) {
        Log.i(this.TAG, "set left temp " + leftTempNum);
        this.leftTempNum = leftTempNum;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void setRightTemp(String rightTempNum) {
        this.rightTempNum = rightTempNum;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int getPowerFlag() {
        return this.powerFlag;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int getWind_level() {
        return this.wind_level;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int getWindMode() {
        return this.windMode;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int getBigAutoFlag() {
        return this.bigAutoFlag;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int getSmallAutoFlag() {
        return this.smallAutoFlag;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int getACFlag() {
        return this.acFlag;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int getLOWFlag() {
        return this.lowFlag;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int getHIFlag() {
        return this.hiFlag;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int getGlassFrontFlag() {
        return this.glassFrontFlag;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int getMirrorBackFlag() {
        return this.mirrorBackFlag;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int getCycleMode() {
        return this.cycleMode;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public String getLeftTempNum() {
        return this.leftTempNum;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public String getRightTempNum() {
        return this.rightTempNum;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int getUnit() {
        return this.unit;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void windLevelMax(int max) {
        this.windMax = max;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int getWindLevMax() {
        return this.windMax;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void dual(int dual) {
        this.dual = dual;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int getDual() {
        return this.dual;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void flow(int flow) {
        this.flow = flow;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int getFlow() {
        return this.flow;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void frontDisFog(int frontDisFog) {
        this.mFrontDisFog = frontDisFog;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int getFrontDisFog() {
        return this.mFrontDisFog;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void autoMode(int autoMannul) {
        this.mAutoMode = autoMannul;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int getAutoMode() {
        return this.mAutoMode;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void setUnit(int unit) {
        this.unit = unit;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void rear(int rear) {
        this.rear = rear;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int getRear() {
        return this.rear;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void airDisplay(int mDisplay) {
        this.mDisplay = mDisplay;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int getAirDisplay() {
        return this.mDisplay;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void Sync(int sync) {
        this.sync = sync;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int getSyncFlag() {
        return this.sync;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void rearDisFog(int rearDisFog) {
        this.rearDisFog = rearDisFog;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int getRearDisFog() {
        return this.rearDisFog;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void autoDisFog(int autoDisFog) {
        this.autoDisFog = autoDisFog;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int getAutoDisFog() {
        return this.autoDisFog;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void autoUpperVent(int autoUpperVent) {
        this.autoUpperVent = autoUpperVent;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int getAutoUpperVent() {
        return this.autoUpperVent;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void steerChairHeat(int steerChairHeat) {
        this.steerChairHeat = steerChairHeat;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int getSteerChairHeat() {
        return this.steerChairHeat;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void leftChairHeat(int leftChairHeat) {
        this.leftChairHeat = leftChairHeat;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int getLeftChairHeat() {
        return this.leftChairHeat;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void rightChairHeat(int rightChairHeat) {
        this.rightChairHeat = rightChairHeat;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int getRightChairHeat() {
        return this.rightChairHeat;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void ACMax(int ACMax) {
        this.ACMax = ACMax;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int getACMax() {
        return this.ACMax;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int[] getInvisibleID() {
        return this.invisibleID;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void setInvisibleID(int[] invisibleID) {
        this.invisibleID = invisibleID;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void maxFront(int maxFront) {
        this.maxFront = maxFront;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int getMaxFront() {
        return this.maxFront;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void leftChairWind(int leftChairWind) {
        this.leftChairWind = leftChairWind;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int getLeftChairWind() {
        return this.leftChairWind;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void rightChairWind(int rightChairWind) {
        this.rightChairWind = rightChairWind;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int getRightChairWind() {
        return this.rightChairWind;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void setAutoLevel(int autoLevel) {
        this.autoLevel = autoLevel;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int getAutoLevel() {
        return this.autoLevel;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void setWindIntensity(int windIntensity) {
        this.windIntensity = windIntensity;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int getWindIntensity() {
        return this.windIntensity;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void setEcon(int econ) {
        this.econ = econ;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int getEcon() {
        return this.econ;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void setRest(int rest) {
        this.rest = rest;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int getRest() {
        return this.rest;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void setFollower(int follower) {
        this.follower = follower;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int getFollower() {
        return this.follower;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void setWindIce(int windIce) {
        this.windIce = windIce;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int getWindIce() {
        return this.windIce;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int[] getVisibleID() {
        return this.visibleID;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void setVisibleID(int[] visibleID) {
        this.visibleID = visibleID;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void setIon(int ion) {
        this.ion = ion;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int getIon() {
        return this.ion;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int getWindModeRight() {
        return this.windMode_right;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void setWindModeRight(int windModeRight) {
        this.windMode_right = windModeRight;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void frontWinHeatSp(int frontWinHeatSp) {
        this.winFrontHeatSp = frontWinHeatSp;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int getFrontWindHeatSp() {
        return this.winFrontHeatSp;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int[] getInvisibleID_REAR() {
        return this.invisibleID_REAR;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void setInvisibleID_REAR(int[] invisibleID_REAR) {
        this.invisibleID_REAR = invisibleID_REAR;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int[] getVisibleID_REAR() {
        return this.visibleID_REAR;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void setVisibleID_REAR(int[] visibleID_REAR) {
        this.visibleID_REAR = visibleID_REAR;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void setHeatSteer(int heat_steer) {
        this.heat_steer = heat_steer;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int getHeatSteer() {
        return this.heat_steer;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void LockRear(int mLock) {
        this.mLock = mLock;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int getLockRear() {
        return this.mLock;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void setRearLock(int rear_lock) {
        this.rear_lock = rear_lock;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int getRearLock() {
        return this.rear_lock;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void setInfo(int info) {
        this.info = info;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int getInfo() {
        return this.info;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void setFilter(int filter) {
        this.filter = filter;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int getFilter() {
        return this.filter;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void setNanoe(int nanoe) {
        this.mNanoe = nanoe;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int getNanoe() {
        return this.mNanoe;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void setAutoSwing(int swing) {
        this.mAutoSwing = swing;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int getAutoSwing() {
        return this.mAutoSwing;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void setZone(int zone) {
        this.zone = zone;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int getZone() {
        return this.zone;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void setAirBag(int airBag) {
        this.airBag = airBag;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int getAirBag() {
        return this.airBag;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void setSoft(int soft) {
        this.soft = soft;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void setNomal(int nomal) {
        this.nomal = nomal;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void setFast(int fast) {
        this.fast = fast;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void setTemp(int temp) {
        this.temp = temp;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int getSoft() {
        return this.soft;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int getNomal() {
        return this.nomal;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int getFast() {
        return this.fast;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int getTemp() {
        return this.temp;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void setAirQuality(int aq) {
        this.aq = aq;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int getAirQuality() {
        return this.aq;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void setAirAOS(int aos) {
        this.aos = aos;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int getAirAOS() {
        return this.aos;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void setPTC(int ptc) {
        this.ptc = ptc;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int getPTC() {
        return this.ptc;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void setUVC(int uvc) {
        this.uvc = uvc;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int getUVC() {
        return this.uvc;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void setCool(int cool) {
        this.cool = cool;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int getCool() {
        return this.cool;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int getBeep() {
        return this.beep;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void setComfort(int comfort) {
        this.comfort = comfort;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int getComfort() {
        return this.comfort;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void setHeat(int heat) {
        this.heat = heat;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int getHeat() {
        return this.heat;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void setInnerCycle(int innerCycle) {
        this.innerCycle = innerCycle;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int getInnerCycle() {
        return this.innerCycle;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void setOuterCycle(int outerCycle) {
        this.outerCycle = outerCycle;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int getOuterCycle() {
        return this.outerCycle;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void setManual(int manual) {
        this.manual = manual;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int getManual() {
        return this.manual;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void leftWaist(int leftWaist) {
        this.mLeftWaist = leftWaist;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int getLeftWaist() {
        return this.mLeftWaist;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void rightWaist(int rightWaist) {
        this.mRightWaist = rightWaist;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int getRightWaist() {
        return this.mRightWaist;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void leftMassage(int leftMassage) {
        this.mLeftMassge = leftMassage;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int getLeftMassage() {
        return this.mLeftMassge;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void rightMassage(int rightMassage) {
        this.mRightMassage = rightMassage;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int getRightMassage() {
        return this.mRightMassage;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void setEnergyConsume(int energyConsume) {
        this.energyConsume = energyConsume;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void setChargeLevel(int chargeLevel) {
        this.chargeLevel = chargeLevel;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int getChargeLevel() {
        return this.chargeLevel;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void setLeftTempLevel(int leftTempLevel) {
        this.leftTempLevel = leftTempLevel;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void setRightTempLevel(int rightTempLevel) {
        this.rightTempLevel = rightTempLevel;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int getLeftTempLevel() {
        return this.leftTempLevel;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int getRightTempLevel() {
        return this.rightTempLevel;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int getRefrigeration() {
        return this.refrigeration;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void setFrontSeatBlower(int frontSeatBlower) {
        this.frontSeatBlower = frontSeatBlower;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int getFrontSeatBlower() {
        return this.frontSeatBlower;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void setManualStatus(int manualStatus) {
        this.manualStatus = manualStatus;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int getManualStatus() {
        return this.manualStatus;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public void setGCleanStatus(int gCleanStatus) {
        this.gCleanStatus = gCleanStatus;
    }

    @Override // com.hcn.autocan.hiworld.gm.air.IAir
    public int getGCleanStatus() {
        return this.gCleanStatus;
    }
}
