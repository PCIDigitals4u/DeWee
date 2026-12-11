package com.pci.dewee.ui.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.pci.dewee.ui.beneficiaryMoreInfo.creditProfile.CreditProfileEntity
import com.pci.dewee.ui.beneficiaryMoreInfo.creditProfile.LoanSourceRoomCredit
import com.pci.dewee.ui.beneficiaryMoreInfo.energyRequirenment.EnergyRequirnmentRoom
import com.pci.dewee.ui.beneficiaryMoreInfo.installingAndCommisiong.InstalltionEntity
import com.pci.dewee.ui.clf.CLFInfo
import com.pci.dewee.ui.clf.MeetingSessionHeldEntity
import com.pci.dewee.ui.data.TypeOfEnterPrise
import com.pci.dewee.ui.gp.AddGpRoomTable
import com.pci.dewee.ui.login.BeneficiaryFieldEntity
import com.pci.dewee.ui.login.Block
import com.pci.dewee.ui.login.ConsentDao
import com.pci.dewee.ui.login.ConsentEntity
import com.pci.dewee.ui.login.District
import com.pci.dewee.ui.login.EducationalAttainmentEntity
import com.pci.dewee.ui.login.EnterpriseCategoryEntity
import com.pci.dewee.ui.login.GP
import com.pci.dewee.ui.login.SmdOptionEntity
import com.pci.dewee.ui.login.State
import com.pci.dewee.ui.login.TblBeneficiary
import com.pci.dewee.ui.login.TypeOfInstallationEntity
import com.pci.dewee.ui.login.UserMasterResponse
import com.pci.dewee.ui.refral.AddRefferalSaveModel
import com.pci.dewee.ui.solar.AddSolarDataSaveRoom
import com.pci.dewee.ui.suryaSakhi.SuryaSakhiRoomEntity
import com.pci.dewee.utill.Converter


@Database(
    entities = [User::class, State::class, District::class, Block::class, GP::class,
        TblBeneficiary::class,UserMasterResponse::class,TypeOfEnterPrise::class,
        AddRefferalSaveModel::class,AddSolarDataSaveRoom::class,CLFInfo::class,CreditProfileEntity::class,
        EnergyRequirnmentRoom::class,InstalltionEntity::class, SuryaSakhiRoomEntity::class,LoanSourceRoomCredit::class,
        MeetingSessionHeldEntity::class, AddGpRoomTable::class, EducationalAttainmentEntity::class,
        EnterpriseCategoryEntity::class, BeneficiaryFieldEntity::class,
        ConsentEntity::class, TypeOfInstallationEntity::class, SmdOptionEntity::class
        ],
    version = 3,
    exportSchema = false,

    )
@TypeConverters(Converter::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun getDao(): AppDao
    abstract fun consentDao(): ConsentDao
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

