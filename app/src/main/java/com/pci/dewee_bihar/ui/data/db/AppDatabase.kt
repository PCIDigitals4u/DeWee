package com.pci.dewee_bihar.ui.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.pci.dewee_bihar.ui.beneficiaryMoreInfo.creditProfile.CreditProfileEntity
import com.pci.dewee_bihar.ui.beneficiaryMoreInfo.creditProfile.LoanSourceRoomCredit
import com.pci.dewee_bihar.ui.beneficiaryMoreInfo.energyRequirenment.EnergyRequirnmentRoom
import com.pci.dewee_bihar.ui.beneficiaryMoreInfo.installingAndCommisiong.InstalltionEntity
import com.pci.dewee_bihar.ui.clf.CLFInfo
import com.pci.dewee_bihar.ui.clf.MeetingSessionHeldEntity
import com.pci.dewee_bihar.ui.data.TypeOfEnterPrise
import com.pci.dewee_bihar.ui.gp.AddGpRoomTable
import com.pci.dewee_bihar.ui.login.BeneficiaryFieldEntity
import com.pci.dewee_bihar.ui.login.Block
import com.pci.dewee_bihar.ui.login.District
import com.pci.dewee_bihar.ui.login.EducationalAttainmentEntity
import com.pci.dewee_bihar.ui.login.EnterpriseCategoryEntity
import com.pci.dewee_bihar.ui.login.GP
import com.pci.dewee_bihar.ui.login.InstallationEntityBihar
import com.pci.dewee_bihar.ui.login.PMSuryaGharEntity
import com.pci.dewee_bihar.ui.login.State
import com.pci.dewee_bihar.ui.login.TblBeneficiary
import com.pci.dewee_bihar.ui.login.UserMasterResponse
import com.pci.dewee_bihar.ui.login.entrpriseNewBihar.TblBeneficiaryNewBihar
import com.pci.dewee_bihar.ui.refral.AddRefferalSaveModel
import com.pci.dewee_bihar.ui.solar.AddSolarDataSaveRoom
import com.pci.dewee_bihar.ui.suryaSakhi.SuryaSakhiRoomEntity
import com.pci.dewee_bihar.utill.Converter


@Database(
    entities = [User::class, State::class, District::class, Block::class, GP::class,
        TblBeneficiary::class,UserMasterResponse::class,TypeOfEnterPrise::class,
        AddRefferalSaveModel::class,AddSolarDataSaveRoom::class,CLFInfo::class,CreditProfileEntity::class,
        EnergyRequirnmentRoom::class,InstalltionEntity::class, SuryaSakhiRoomEntity::class,LoanSourceRoomCredit::class,
        MeetingSessionHeldEntity::class, AddGpRoomTable::class, EducationalAttainmentEntity::class,
        EnterpriseCategoryEntity::class, BeneficiaryFieldEntity::class, CustomerProfileEntity::class,
        SolarServiceEntity::class, PMSuryaGharEntity::class,
        InstallationEntityBihar::class, TblBeneficiaryNewBihar::class],
    version = 3,
    exportSchema = false,

    )
@TypeConverters(Converter::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun getDao(): AppDao

    companion object {

        @Volatile
        private var instance: AppDatabase? = null
        private val LOCK = Any()

        operator fun invoke(context: Context) = instance ?: synchronized(LOCK) {
            instance ?: buildDatabase(context).also { instance = it }
        }

        private fun buildDatabase(context: Context) = Room.databaseBuilder(
            context.applicationContext,
            AppDatabase::class.java,
            "DeWee DB"
        ).build()

    }
}

