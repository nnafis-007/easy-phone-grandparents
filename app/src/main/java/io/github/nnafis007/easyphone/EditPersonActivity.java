package io.github.nnafis007.easyphone;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.ContactsContract.CommonDataKinds.Phone;
import android.text.InputType;
import android.widget.EditText;

public class EditPersonActivity extends EditActivity {
    private static final int PICK_CONTACT = 2;
    private Store.Person person;
    private EditText name, phone, whatsapp, messenger;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        person = store.person(getIntent().getLongExtra("id", 0));
        final boolean isNew = person == null;
        if (isNew) {
            person = new Store.Person();
            person.id = System.currentTimeMillis();
        }
        start(isNew ? getString(R.string.add_person) : person.name);
        picture(false, store.picture(person.id));
        button(R.string.from_contacts, Ui.WHITE, new Runnable() {
            @Override public void run() {
                try {
                    startActivityForResult(new Intent(Intent.ACTION_PICK, Phone.CONTENT_URI), PICK_CONTACT);
                } catch (android.content.ActivityNotFoundException e) {
                    toast(R.string.cannot_open);
                }
            }
        });
        name = field(R.string.name, person.name, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        form.addView(ui.text(getString(R.string.leave_blank), 15, Ui.MUTED, false), ui.lpm(Ui.MATCH, Ui.WRAP, 0, 4, 12, 0, 0));
        phone = field(R.string.phone_number, person.phone, InputType.TYPE_CLASS_PHONE);
        whatsapp = field(R.string.wa_number, person.whatsapp, InputType.TYPE_CLASS_PHONE);
        button(R.string.wa_same, Ui.WHITE, new Runnable() {
            @Override public void run() { whatsapp.setText(phone.getText()); }
        });
        messenger = field(R.string.ms_user, person.messenger, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        button(R.string.save, Ui.GREEN, new Runnable() { @Override public void run() { save(); } });
        if (!isNew) deleteButton(person.name, new Runnable() {
            @Override public void run() { store.deletePerson(person.id); }
        });
    }

    private void save() {
        String n = value(name), ms = Links.messenger(value(messenger));
        if (n.isEmpty()) { toast(R.string.need_name); return; }
        if (ms.isEmpty() && !value(messenger).isEmpty()) { toast(R.string.ms_bad); return; }
        if (value(phone).isEmpty() && value(whatsapp).isEmpty() && ms.isEmpty()) { toast(R.string.need_way); return; }
        person.name = n;
        person.phone = value(phone);
        person.whatsapp = value(whatsapp);
        person.messenger = ms;
        store.save(person);
        keepPicture(person.id);
        if (!person.whatsapp.isEmpty() && Calls.installed(this, Calls.WHATSAPP) && !Calls.whatsappReady(this, person.whatsapp)) {
            new AlertDialog.Builder(this).setTitle(R.string.wa_missing_t).setMessage(R.string.wa_missing)
                    .setPositiveButton(R.string.ok, null)
                    .setOnDismissListener(new DialogInterface.OnDismissListener() {
                        @Override public void onDismiss(DialogInterface d) { finish(); }
                    }).show();
        } else {
            finish();
        }
    }

    @Override protected void onActivityResult(int code, int result, Intent data) {
        super.onActivityResult(code, result, data);
        if (code != PICK_CONTACT || result != RESULT_OK || data == null || data.getData() == null) return;
        String photo = null;
        try {
            Cursor q = getContentResolver().query(data.getData(),
                    new String[]{Phone.DISPLAY_NAME, Phone.NUMBER, Phone.PHOTO_URI}, null, null, null);
            if (q == null) return;
            if (q.moveToFirst()) {
                name.setText(q.getString(0));
                phone.setText(q.getString(1));
                photo = q.getString(2);
            }
            q.close();
        } catch (SecurityException e) {
            toast(R.string.set_calls);
        }
        if (photo != null) takePicture(Uri.parse(photo));
    }
}
