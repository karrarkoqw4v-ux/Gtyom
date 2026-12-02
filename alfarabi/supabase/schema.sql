-- ============================================================================
-- قاعدة بيانات الفارابي على Supabase  (ألصقها كاملة بـ SQL Editor ثم اضغط Run)
-- تحاكي بنية Firebase Realtime Database الحالية (مسارات على شكل شجرة) حتى يشتغل التطبيق بدون تغيير بالميزات.
-- آمنة لإعادة التشغيل: تقدر تلصقها أكثر من مرة.
-- ============================================================================

-- الجداول -------------------------------------------------------------------
create table if not exists public.rt_docs (
  key  text collate "C" primary key,          -- مثال: accounts/a123 ، chat/g3/m5
  v    jsonb  not null,
  seq  bigint not null default 0              -- رقم التغيير (للمزامنة اللحظية)
);
create table if not exists public.rt_tomb (
  key  text collate "C" primary key,          -- المحذوف (لإبلاغ الأجهزة)
  seq  bigint not null
);
create table if not exists public.rt_cfg (
  prefix text primary key,
  depth  int  not null                         -- عدد أجزاء المسار التي تكوّن «وثيقة» واحدة
);
create sequence if not exists public.rt_seq;
create index if not exists rt_docs_seq_idx on public.rt_docs (seq);
create index if not exists rt_tomb_seq_idx on public.rt_tomb (seq);

insert into public.rt_cfg(prefix, depth) values
  ('accounts',2),('records',2),('chat',3),('typing',3),('seen',3),('acc_dev',3),('devices',3),('fcm',2),
  ('school',2),('ministry',2),('ministry_img',3),('handouts',2),('handout_files',3),('plans',2),('plansSeen',2),
  ('votes',3),('stats',3),('updates',2),('ota',2),('ota_files',3),('ota_web',2),('site',2),('site_apk',2),
  ('config',2),('usage',2),('usagesrc',2),('rat',2),('chk',2),('lastdev',2),
  ('bots/def',3),('bots/usr',3),('bots/perm',3),('bots/in',4),('bots/out',5)
on conflict (prefix) do update set depth = excluded.depth;

-- الحماية: لا وصول مباشر للجداول، فقط عبر الدوال أدناه ------------------------
alter table public.rt_docs enable row level security;
alter table public.rt_tomb enable row level security;
alter table public.rt_cfg  enable row level security;
revoke all on public.rt_docs, public.rt_tomb, public.rt_cfg from anon, authenticated;

-- ترقيم التغييرات + سجل المحذوفات --------------------------------------------
create or replace function public.rt_touch() returns trigger language plpgsql as $$
begin new.seq := nextval('public.rt_seq'); return new; end $$;
drop trigger if exists rt_docs_touch on public.rt_docs;
create trigger rt_docs_touch before insert or update on public.rt_docs for each row execute function public.rt_touch();

create or replace function public.rt_tomb_ins() returns trigger language plpgsql as $$
begin
  insert into public.rt_tomb(key, seq) values (old.key, nextval('public.rt_seq'))
  on conflict (key) do update set seq = excluded.seq;
  return old;
end $$;
drop trigger if exists rt_docs_tomb on public.rt_docs;
create trigger rt_docs_tomb after delete on public.rt_docs for each row execute function public.rt_tomb_ins();

-- أدوات داخلية -----------------------------------------------------------------
create or replace function public.rt_depth(p text) returns int language sql stable as $$
  select coalesce((select depth from public.rt_cfg
                    where p = prefix or (p >= prefix || '/' and p < prefix || '0')
                    order by length(prefix) desc limit 1), 2)
$$;

create or replace function public.rt_strip_nulls(j jsonb) returns jsonb language sql immutable as $$
  select case when jsonb_typeof(j) = 'object' then jsonb_strip_nulls(j) else j end
$$;

create or replace function public.rt_setpath(cur jsonb, sub text[], val jsonb) returns jsonb language plpgsql immutable as $$
declare i int; n int := array_length(sub, 1);
begin
  for i in 1 .. n - 1 loop
    if jsonb_typeof(cur #> sub[1:i]) is distinct from 'object' then
      cur := jsonb_set(cur, sub[1:i], '{}'::jsonb, true);
    end if;
  end loop;
  return jsonb_set(cur, sub, val, true);
end $$;

-- كتابة (PUT) ---------------------------------------------------------------------
create or replace function public.rt_put(p text, val jsonb) returns void language plpgsql security definer set search_path = public as $$
declare segs text[]; l int; d int; k text; sub text[]; cur jsonb; e record; is_nil boolean;
begin
  p := btrim(p, '/');
  if p = '' then raise exception 'empty path'; end if;
  is_nil := (val is null or val = 'null'::jsonb);
  if not is_nil then val := public.rt_strip_nulls(val); end if;
  segs := string_to_array(p, '/'); l := array_length(segs, 1); d := public.rt_depth(p);
  if l >= d then
    k := array_to_string(segs[1:d], '/');
    sub := segs[d + 1 : l];
    if array_length(sub, 1) is null then
      if is_nil then delete from public.rt_docs where key = k;
      else insert into public.rt_docs(key, v) values (k, val) on conflict (key) do update set v = excluded.v;
      end if;
    else
      select v into cur from public.rt_docs where key = k for update;
      if is_nil then
        if cur is not null then
          cur := cur #- sub;
          if cur = '{}'::jsonb or cur = '[]'::jsonb then delete from public.rt_docs where key = k;
          else update public.rt_docs set v = cur where key = k; end if;
        end if;
      else
        if cur is null or jsonb_typeof(cur) <> 'object' then cur := '{}'::jsonb; end if;
        cur := public.rt_setpath(cur, sub, val);
        insert into public.rt_docs(key, v) values (k, cur) on conflict (key) do update set v = excluded.v;
      end if;
    end if;
  else
    delete from public.rt_docs where key = p or (key >= p || '/' and key < p || '0');
    if not is_nil then
      if jsonb_typeof(val) = 'object' then
        for e in select * from jsonb_each(val) loop perform public.rt_put(p || '/' || e.key, e.value); end loop;
      else
        insert into public.rt_docs(key, v) values (p, val) on conflict (key) do update set v = excluded.v;
      end if;
    end if;
  end if;
end $$;

-- دمج (PATCH) -------------------------------------------------------------------
create or replace function public.rt_patch(p text, val jsonb) returns void language plpgsql security definer set search_path = public as $$
declare e record;
begin
  p := btrim(p, '/');
  if val is null or jsonb_typeof(val) <> 'object' then perform public.rt_put(p, val); return; end if;
  for e in select * from jsonb_each(val) loop
    perform public.rt_put(case when p = '' then e.key else p || '/' || e.key end, e.value);
  end loop;
end $$;

-- قراءة (GET) --------------------------------------------------------------------
-- o: {"ob":"$key"|"حقل","last":n,"first":n,"start":"..","end":"..","eq":json,"shallow":true}
-- النتيجة: {"doc":قيمة}  أو {"keys":[..]}  أو {"rows":[[مفتاح,قيمة],..]}
create or replace function public.rt_get(p text, o jsonb default '{}'::jsonb) returns jsonb language plpgsql stable security definer set search_path = public as $$
declare segs text[]; l int; d int; k text; sub text[]; cur jsonb; rows jsonb; ob text; lim int; lim_first boolean := false;
        st text; en text; eq jsonb; q text; pre text;
begin
  p := btrim(coalesce(p, ''), '/');
  o := coalesce(o, '{}'::jsonb);
  if p = '' then
    if coalesce((o->>'shallow')::boolean, false) then
      return jsonb_build_object('keys', coalesce((select jsonb_agg(r order by r collate "C") from (select distinct split_part(key, '/', 1) r from public.rt_docs) s), '[]'::jsonb));
    end if;
    raise exception 'use a path';
  end if;
  segs := string_to_array(p, '/'); l := array_length(segs, 1); d := public.rt_depth(p);
  if l >= d then
    k := array_to_string(segs[1:d], '/'); sub := segs[d + 1 : l];
    select v into cur from public.rt_docs where key = k;
    if cur is null then return jsonb_build_object('doc', null); end if;
    if array_length(sub, 1) is null then return jsonb_build_object('doc', cur); end if;
    return jsonb_build_object('doc', cur #> sub);
  end if;
  pre := p;
  if coalesce((o->>'shallow')::boolean, false) then
    return jsonb_build_object('keys', coalesce((
      select jsonb_agg(c order by c collate "C") from (
        select distinct split_part(substr(key, length(pre) + 2), '/', 1) c from public.rt_docs
        where key >= pre || '/' and key < pre || '0') s), '[]'::jsonb));
  end if;
  ob := o->>'ob'; st := o->>'start'; en := o->>'end'; eq := o->'eq';
  if o ? 'last' then lim := (o->>'last')::int; elsif o ? 'first' then lim := (o->>'first')::int; lim_first := true; end if;
  select coalesce(jsonb_agg(jsonb_build_array(key, v) order by key collate "C"), '[]'::jsonb) into rows from (
    select key, v from public.rt_docs
     where (key = pre or (key >= pre || '/' and key < pre || '0'))
       and (ob is null or ob = '$key' or (eq is null and st is null and en is null) or
            (eq is not null and v -> ob = eq))
       and (ob is distinct from '$key' or st is null or key >= pre || '/' || st)
       and (ob is distinct from '$key' or en is null or key <= pre || '/' || en)
     order by (case when lim_first then null else key end) desc nulls last,
              (case when lim_first then key else null end) asc nulls last
     limit coalesce(lim, 1000000)
  ) t;
  return jsonb_build_object('rows', rows);
end $$;

-- التغييرات منذ رقم معيّن (للمزامنة اللحظية) -------------------------------------
create or replace function public.rt_changes(since bigint, pfx text, lim int default 500) returns jsonb language plpgsql stable security definer set search_path = public as $$
declare r jsonb; mx bigint;
begin
  pfx := btrim(coalesce(pfx, ''), '/');
  select coalesce(jsonb_agg(jsonb_build_array(seq, key, v, del) order by seq), '[]'::jsonb), coalesce(max(seq), since) into r, mx from (
    select * from (
      select seq, key, v, false as del from public.rt_docs
       where seq > since and (pfx = '' or key = pfx or (key >= pfx || '/' and key < pfx || '0'))
      union all
      select seq, key, null::jsonb, true from public.rt_tomb
       where seq > since and (pfx = '' or key = pfx or (key >= pfx || '/' and key < pfx || '0'))
    ) u order by seq limit lim) x;
  return jsonb_build_object('max', mx, 'cur', (select coalesce(last_value, 0) from public.rt_seq), 'rows', r);
end $$;

-- استيراد دفعة وثائق (للنقل من Firebase) --------------------------------------
create or replace function public.rt_import(docs jsonb) returns int language plpgsql security definer set search_path = public as $$
declare e jsonb; n int := 0;
begin
  for e in select * from jsonb_array_elements(docs) loop
    insert into public.rt_docs(key, v) values (e->>'k', public.rt_strip_nulls(e->'v'))
    on conflict (key) do update set v = excluded.v;
    n := n + 1;
  end loop;
  return n;
end $$;

-- إحصاءات للتحقق بعد النقل ---------------------------------------------------------
create or replace function public.rt_stats() returns jsonb language sql stable security definer set search_path = public as $$
  select coalesce(jsonb_object_agg(r, c), '{}'::jsonb) from (select split_part(key, '/', 1) r, count(*) c from public.rt_docs group by 1) s
$$;
create or replace function public.rt_ping() returns jsonb language sql stable security definer set search_path = public as $$
  select jsonb_build_object('ok', true, 'now', now(), 'docs', (select count(*) from public.rt_docs))
$$;

-- الصلاحيات: المفتاح العام (anon) يقدر يستدعي هذه الدوال فقط -----------------------
grant execute on function public.rt_put(text, jsonb), public.rt_patch(text, jsonb), public.rt_get(text, jsonb),
  public.rt_changes(bigint, text, int), public.rt_import(jsonb), public.rt_stats(), public.rt_ping() to anon, authenticated;
