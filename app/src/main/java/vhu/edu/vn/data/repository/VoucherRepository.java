package vhu.edu.vn.data.repository;

import java.util.List;
import vhu.edu.vn.dao.VoucherDAO;
import vhu.edu.vn.database.DatabaseHelper;
import vhu.edu.vn.models.Voucher;

/** Feature persistence boundary; invoked by TaskViewModel's worker. */
public final class VoucherRepository {
    private final VoucherDAO local;

    public VoucherRepository(DatabaseHelper helper) {
        this.local = new VoucherDAO(helper);
    }

    public List<Voucher> getAllVouchers(boolean onlyActive) { return local.getAllVouchers(onlyActive); }
    public Voucher getVoucherById(long id) { return local.getVoucherById(id); }
    public Voucher getVoucherByCode(String code) { return local.getVoucherByCode(code); }
    public long insertVoucher(Voucher voucher) { return local.insertVoucher(voucher); }
    public boolean updateVoucher(Voucher voucher) { return local.updateVoucher(voucher); }
    public boolean setActive(long id, boolean active) { return local.setActive(id, active); }
    public boolean deleteVoucher(long id) { return local.deleteVoucher(id); }
}
