package com.onlasdan.nox.data.local

/**
 * A v2 envelope produced by the pre-v3 writer, kept as a compatibility
 * fixture. Its payload, passphrase, device id, counter and timestamp are
 * intentionally fixed so the legacy read path is exercised verbatim.
 */
internal object LegacyBackupFixture {
    private const val LEGACY_COUNTER = 7L

    /** Passphrase that sealed the fixture. */
    val passphrase: String = "correct horse battery staple"

    /** Plaintext backup payload sealed inside the fixture. */
    val payload: String = "{\"app\":\"Nox\",\"version\":1,\"marker\":\"legacy-v2-fixture\"}"

    /** Opaque device id stored in the v2 outer metadata. */
    val deviceId: String = "legacy-device-fixture"

    /** Backup counter stored in the v2 outer metadata. */
    val counter: Long = LEGACY_COUNTER

    /** Creation timestamp stored in the v2 outer metadata. */
    val createdAt: String = "2026-01-02T03:04:05Z"

    /** Complete v2 envelope JSON. */
    val envelope: String =
        "{\"counter\":7,\"createdAt\":\"2026-01-02T03:04:05Z\",\"data\":\"Upqe2rN70FVXD+J1S8Iw2cInyDOZAyEfFh" +
            "EZ39quVZHnytz2CVmH8LIP15Tq7vIE8gAe+/dIzNTgJ8RuZuZhf6BW/erZ2Q==\",\"deviceId\":\"legacy-device-" +
            "fixture\",\"kdfParams\":{\"iterations\":600000,\"kdf\":\"PBKDF2-HMAC-SHA256\",\"keyLen\":32,\"saltLen\"" +
            ":16},\"kdfSalt\":\"DhqHHxBmgezXEN4v/oQX5Q==\",\"kemCt\":\"KAMUru0IA2YMrWKdCdxMgmGoSKtsABHvvoIlx19" +
            "6G9+QrQtYFguU+wx57u9Q8S++qfMlQfuCJBO0C2zvEOqnpQ4qTrOdVriVGdAMYQSBbz4wvA5gb72QUYaSJkRUlQLqa" +
            "UwFB2Ju9lSMH/9UtAMHnDuKaoywktJkc+cK5aJByDL4ApUMFavNyvyCgyH64uD4vTHoK8e0p8l3a4lOeP3trKJMjE5" +
            "FevVznBM3Z1o8fOjWCdwPUx//BC7/zuGaCcu0tryKIO7Lz29Y3otRI3LReRE8fZK1wxDZzysw1VhuOrUt2hMezg97S" +
            "ysqXp5UpT2z9mO3IR4w7nDrtGjI5CWBk5K0EqtGjq0rtstq3Pc5MH5krKsdDQjVpDE79IeF1Jf4AwphQ8OvIj/Il4e" +
            "DY8MjBbZHBOs2HnlXqQQaK/m7xWdHTdb+PoUqv2szonNEcfqwCNwm8xgC3evLm8gurvpXHAS1YNMyMDxRFDona6JDo" +
            "p5yKKc5bgFhqaM6oPfEseyjFwaQaramoIdUAPeJsOJL9ca4Xx7rf1TOfR4LwhOY0eIjF1aCOJCS1GmUyhvPRyjBXTs" +
            "WcrzTlR3fKA+Hr7svdKnNZE6YiRzFdL4hY93v6Be3aP+Y4UD1T+1m1pUHNZ3weEbgZJRAzg30knJbNfZCYaY2H9P9A" +
            "Ol9n5PUMgcH/226ba1N/d2KJyzAdR7R03pKNcLjzCuRVfUjS4sdRE/AqbfcryjWzNMj0fkNew8mrx3nWfPXRwqg+Cj" +
            "OfquZexKAeAafboOuxp+hBYgG9+kvR00VNRICo86eg/BnPXfPNCiuJv6WOJNr1Yf85LemfGA6KsFwCY5XvP94DedHO" +
            "7iVYsh562Anag0beqRQyNbBrEzWYK6NNZdbSjjPSBDBl2Y8O4WKGsNzPG+2UeqPmgjoBuS8UkVwe6NjFTaIpwd+MCx" +
            "wiEcjATaCDzzEUg0twIeuMTOJrwujHzktg9Nw4Vfj/ZzwtZiHY1+EHcm5tE27DinjmoFDz8w8gkoTm/bIejrM9ygBS" +
            "RPoO3ouBIcbi+z3KJI4wxDiZ2FoMSuQKL6Oj/FOpeCkLgkH/hu9xWhUrbKWSnv37PKLbmIKIK99slyT19EeKV6UddP" +
            "VdsGzp0LTPXR7cGAWnIVQ3v5S3d7IB6uC70HhU36qU1aBUcrzNTaa8AJSqVdlNzsh4t2ADzTjmV/a6C5hcnLc3bvjG" +
            "lkLasl/7K6WjWTXzaHGUSDu3QyjRhKFDNH+EB1/fIyPQfR5S+HU2eSr6Zvl3H9WTO2MG+/IETI3396bTRTRiDMDV1W" +
            "TJXNwl0t/cSwtL4KbxhAYjClvfsCVvZQs8QAz9sRXYoNZ22XtuXiTB+kuKV/GeLDRX1bqgF7NbLRrWE3KCG8tMXRLu" +
            "oSc0urJjcSRItj3hEiJsLdRKcDwctMdfAypV5vGRfLH6pDomMX29PSIl3t1BZo=\",\"mldsaPub\":\"PPd/+mRtPPgsq" +
            "p2Hw/hUM3b9uwfZZfkX0lvcQ3Uq7ieJtRuuWw2FezCcRQR73RA+IwWDU1QOyetr0pOQsGVTMBYeNJ5sgoaBmSdgMdB" +
            "yaQjk7CBbi/j8KPgoHSFFaXpAo/rjgFUfaOFAzqWHGoqDxYPKWRrLWW4rrsK0bUCm8qg/TfnBCcwz4FajxeeT87uVv" +
            "Mu9yLzzdjXgHzepNWHz7wgS0iFq+mxIzs7r632rSgkZczuRWmKD0fd6wAv/0cxQ69wLvwod48eOyz6miOXNXt1QOGg" +
            "pwWUFuophsYFA6Mq8HCjmlvFPobQAlCsUh7E/WJejwKmr2L5XYDPkSekL+d0HxiXFMAjjnS5T16w2PKlbXkTLgmHhP" +
            "OJ5i7qBw1WjhXf/9rnb46MQltZo7x8+9X1o3ByooX1nh3uhg013RjyB4EXvJS9pmfAwIRGG+MrS8HRMtZAScuVuX1f" +
            "71np3cnwmcsjKVQ1rMpiRF3uu2QbQlvJOG/ZspUeiKR+V74Ky4l91OjVJ1t+GblF4maWn0aNO/lcP3z1EYHXxkrj/l" +
            "7JNi6naHhKuue1xV/AmvKuZrACjSqb7sgxVa8qXvaM+z2QyaftnsigXHm6VwGFuqjDgD8QwdEuOMhKwaBVCBiXX2rq" +
            "+f/w21rU53sLoCjIm7Sl//0VU1myW25TFZgjJ9Y2NTT7oO2RiHXytYQKkTmM5Nl4P6xoyH3ouNOaCmQ+cOpgEzBAlD" +
            "6+tiYH+YjpBHJGQ1NlxQ7O5KVcRekvM4eolA0jQ3aOvgp8YUtxK1sx7QV4KF8rJfpUq6TqIQJMHguJSKZxOluPQUzA" +
            "T8DPt8Mds2vfafzWvw9Txx0fjAQqCYltiJ0xMLza077YOli1/m3CiwsgPmxfJg7sHNMzkBl7t0ZFfpg8j5HlD1Sfva" +
            "4Fh7ly+jZcvgrXF3FuJq0IYYPNfNqI9J3oHoygaYtjele3f39/1I+cNYua9fJ7wegqtp7xqAQSU9+TQjf8OQ0eRYwa" +
            "MJ1EE2SgpOFOCmp21nidGZpgmgJOZH+h/qCrUGZf4MuX3tCVNYYQIhDJC9wnaQbWaeCzksiagBduvlFJHwHdF79EbM" +
            "SjR/hv7mvZ19JfcBTu5BpDROF0uGQyBFyAprBSVr56+eHxGcpmzznAmz5HfqFhNSPuvRUlQpj+q79vyemWSsDb/XRm" +
            "jj44QJL0zqk/iPw+Lf1CzFEQic94MlC5m6u5eoQaFqGl9MxnxBqFzrsmNQZJgE6Emp8ba7fqxFRe51pdaSMf+kxzBa" +
            "C1I7y0OkEW2Ja1D9jnqwwGXoboibTei6W3FLPX/DszAk/DUDZFIpBjOnIt5bNfJ7G6UZqnN/Bi3fOPbQUXbLKvwp/E" +
            "xzx8hbShlVWqKw2y5ewmHNl03pQwtYBKoNtBPpNGRwaVdtH8SXR+/Z9lanGoJQ9MwXyb1/CcxLmi1bxzVnIdJ57Ipw" +
            "qZGxdKuSYnv/30ayg5VBZe7DIsIN14I842lVbg7lWNRz9im0kHtm3uy3A8ECqzX2WfSZ/6UaUlRzyZhOjnARrDLkk+" +
            "37Mlkt44ILnLd8Wc0R9Kujcg1sBvazRxdh5IIBdl8bld2ITh1if1BNEXeu2cgX1UKm65uJuew+XBDGhSQw6yI0nJ7o" +
            "WB55emqVXXwXPjnIVm8YxW3oObYaLzen5HDMD7jxSht3y3keS75AZf44WJSzLdANcVA9597kNT22qWn7+NN3/SE9Uc" +
            "04RqD4SRe2mySR4or7kkhJBciZ9t+PtA10LDqvD2ExfGj+a7R6OaHD5hobHvsq5KWVvPH6w0gFUTD7hs8Eq+Y+EMwH" +
            "638u1DF/kZI/eiFe9FJTP2TULjRTPucSh5PfQmyqtq0AZfPOEXwsuh9Ivsx/htPPJYPfcua7IdeCnDUyfJyUaF3ERJ" +
            "2euzMwJGl5TWNm0lPAHGWc30nuvc8qmSF7SqpHuZrZPMSTCzAu85V53uxRth/+lLhGTn6H/ZLB3Dvzgfu+RQ8ap5Yt" +
            "2RAS4wtftQ/VVvVRg5b3gpa4aML9t63JIxPPVfYmBVJB2XXO0gdLbo6V1lTzTukGUen9xrDmiAOVEKmbfCokKy3StJ" +
            "5PBYDLRJHqORWvH+1vOtcPnQWZsVuNAlI2Qj1DAtZ7K3VyKVGZd6RApkYpIHqk4nEKQlrMLS2PSsUwOfCz8R5VjGkZ" +
            "9tdCRBQK2sHugB23nWmrC0iABI5uyC8DxcveaYQ0VZS4cuEe6Ehm9u1No7v2pXjmYOIxaBGUlc0Dl7OgtX7iEAGJsQ" +
            "gZdw0w9gsGzlcZKeyZ52xxGg97xLWbIhdAt9TU5gDtX/OXSPaPq0bE8P1+T3KSSQAUe94JU6ng5ueAI3xYN3dAwqcc" +
            "bvOV0lky+suWAA8kBLjFWR+LDNLFFt3wxX9kWwB6FtBTYvRwur9AfxjzGKoGyPdxHh+v0fBv3Xx6PDlFX69dba5PBu" +
            "7ZHSyDdf4Jxsyq6hfvHrGoCmWtx40vHJ8Whb4h6EhxrnbnlWVhmFvPa3ixUn/PZkjafZrp5UoSDNRrf4V1owk2/pRA" +
            "q8AlXx6Jc0wnr8tSeJoPkcwF3JQaa05eYB6fwmKJD3a0mUAgAqsID88XOeUq5qnNYZN6ZY=\",\"mlkemPub\":\"7JpVt" +
            "gtlUDSfpbQEFepVeSyLt9Iuy8aybCWKyeCsBIl2O7a7DlKv1nxxAJqAlXB1wicEElQNhAmO9cTPgYS+0oASThFHHNu" +
            "EYzUdjMYSWpa3/SUH/5ko4od9PYvGDLLF+8k2TTGPdhOpNHNxqXKdlvirk+DHWvIXpnGTFwFnY3BulMbKf2d/1YwTO" +
            "eAi4dSBpKIqtVx6u1xPAnBY2ylRCpxhy/VvF/u12wccb1iqqkRKYumVdHdI0UF+YuKOI0DFtWNY1vii9SdL5XK99Ka" +
            "GUOtfzKGaFqel/SrNsSWuEUp6l0kEvsJ7B8EZfGXJ4cWYOOktyFlGvLFb5IzDdXlOcMeImPvJhOIpPYIGtfV6/xtZ2" +
            "HKUZrwUjExduGhR26oj9ICGBSGa9EA1Jtsim+lUbjkPOhLAkvyVcfmTHiWQvHpjK2OvHYeZouJKrfss1KJJt3xrLIL" +
            "EdTG8a3NPJnqvz+jFxMMjgHgxb6iCFkBzcJPLtgC8XNaa3ainIscfiRazG6GoWtkanZw7wlZeF9g01aSGGEtmwxBFZ" +
            "vJHaubHNRRhoyxgeagRk4gW9SS3YwAPs/cEL6SjP7egcwdhWxfH9AA7aUai/XFbMITKlwHOVMbBGWKLY7RV0fF8THB" +
            "NlApGqYhGTztzOAEt9dYDvrUr3sSHDkOnCme5XhLPGAt94WQrt3RGlqiOLSkB7LiknyyoLrodw+ZFilYNsyoq1pJ4B" +
            "SVZCxNb4/ivrGuoXNI4zcWwhme8Xyl+MeaJhMKC99F/fDpeWcmqwItGM2N4sNRmMYCJu0pvAltWy4KM9NBhQvyEaYk" +
            "3IgJc9LiPlOpFTgobrWO7E4goI/pf/qaUHDVOZNahZhSawyCf7VZdP/x2PWwg7ovEY7rJiRjJV2NMHcdwWxfHjBkNl" +
            "ivGJkt3LUxKiJiUQkPAmHpHPgB1X7Wb9ppfaEpvGRtDwMcQMpFf18VFyal1cONAqTpOmlwiORjLNWuZtzC1ZQIhpXc" +
            "a8hcQFehtBOZWu/YhZlubE4xr/OO2m1OmkWpZLiBzRuB9FMGPHjHGIuq2VjSIBWNEiwcI9/m9DXSwE2IlWHdYbtkm9" +
            "eMHABWitWNqvLgpdLpSoHpflafCKnik6uPEYnAM3Txx7XJAUrpVa9IOatox8SNwnREFFCuZzWWv5IYZsZcD6JsBM/O" +
            "FP+eN4LR52tNzQ2cYZ7CENgDHQhKl0iYgENNmQaC4GmxI+UWNlVcG7ItXeFSphEI76eSkqQBxDlKl+oMX0EeTQnaLw" +
            "FEa95AZC+Y0mJgq3vUEyouBy9wjENVILWI7Sjp4MFaJ/2NxYpUhruwKnGCmuyoLtEJsrPLE76pFR8BgQdVhY3tzzSh" +
            "Zq6R5vWB8N/BBZhCpDlFI7NcLjMMybNdfb/dIoDG5KdufKldAv4ep32od2Aog4MQBNkO3RPRx9qeJa3JbMvivD3aIe" +
            "nqwcQsAShkA5lcPrfAuHjw1yyWxyUAhTRRdOpywQGSxxydPWwBvjvpvi3w/NUFFPfqJnyKINuIwO0aQr5g5G+FlyWW" +
            "QJsbRKJlx2wvsjNnqKIwh2EjHt6tVRESK3XY7/TYNkQA=\",\"nonce\":\"Y3gzRAzx1vt56s1X\",\"signature\":\"Bpv" +
            "JEEI69hGY9pjpEG9UPuRyvKZTERuz+su9KAZEXpdhhMwzq2JPUj+gOX153i5grw2I/HkzQSZJ0EmzW7MQLxbi7HmfK" +
            "ZUzsOp8kCB91x8/X2jcCf8YksHImCp2kLFNjpzf8gbZKkx+jfVf2tOb0g0Li/sDKKQfdmiClVwl0fEvOmxTR99TmAK" +
            "0QCPwkr2NSYc18rie4X0Gp/406xMoxNdH++ELMs1VUof7EKA9VWCt3UEb6jVulc1cp0Yb+5pXcqI6S64JcGbAWtFWF" +
            "mioJ8WiQHqqcsUgydWhPwyBppkuGtmHyJke5ou5LWX94mYrfFMt+KdpdQ5WqbjM2FJFnb7xHOHwg5K1RGnCgu/7/Uk" +
            "6ia58qjHE9kjd7yroFur1ickV9eGNuBrfPuRG7VFUPCYqacWUQvVTJqDXQLkdP1LozOcuFF1pAqEoQeAW0VhAeakau" +
            "KnXuzs1uQxzR1QGTOD9LlmBPJd8bkUseQVKsQObDQkYBkVDZI4aTjD+3135ouYaUIQ+TaBLcU7yjR+knRcVETgi5j8" +
            "rVPBGWHcotvGnL+8poFQ58nSlcCv/zdqFVFYFJX+cJqFfgnpRugErdUy4qoxGvi4mv7o9iB259Opmr7y8rpuxxRUlY" +
            "94Mn4KSuIwb13/T3YFa+TCKD4R0yF3iItmW/nrKiT+n7ym3UmXcBOKvhAf62PAiwIw9dcKZHpgxT5Om6jHEInKTcuU" +
            "tol6DYSIzmxyloi0F+pJPmQ12MM/eNuNNXwq4tUTLfqgLvp7e8bi0B8PYG5mPBxTZoTz2OCdXiQLKrGXmnUt+H2ZRP" +
            "6ejQx0d0ekQZAlhmVmYBgQW+SvLF2IUl2LeO1j/vX8dVpq0u/VYFnHpIxzxxhjeWbNBdDE9PEgLCoihd2Cddj9kB+w" +
            "ndsPer3tSItz3b08Bop1t9CuJ7yz5mNdEVTFrWR7Pb1S51wjBS9qsfTC85vA8skqWprVTOn8jPrr3YPzr5y3zWgJw2" +
            "J3TGK4b9ffhboPNBqFtQ3G1zPm6KYJBrI4Tn4H42oJscBztqQz0ILxjwlAd6zSJZsADR8U6HZVmz9TkO5jUTxb/on1" +
            "Kl0VJ+bsjziTEE5/Ixq/PYXWDG4m/CWVivUX0tsEKmeyMWEpnD+2XIvjb+RqiIuO2OdPV/Af7VEl85mu7Ue7ZJIyEZ" +
            "tYzRtOFY8vfFNm1P/QotKGH4ScIzpsYF5k/nBAp+ZEpx2c5lDd5zrJey56M0L3YIceBtmVEaNH6cjAwcs+TKGVAzxJ" +
            "+6T48OVxXNJpIGJT5eWa/84w8hdVtMEtRwmcsxN//GJPsdA0TqT4rILnDiduTiIIq1bx0XLRLhj5XBTthhwNgoN+0V" +
            "SqaIHOeAngKPAu3G118/BbAPUMM3MtdhEBhvu3Jiw2sqn/UTaANCzkpKAhJR3uuq6AL7nwZevmJSi134sy0YcQWVGP" +
            "xoUDMsFKGLd2ctbqQSCUqugYeuA9bqP0ZjCAcOv0zgWG6LBvy1QOFJWX3XZC7GkGklnDL43REK4vZXgojelxrpsB/0" +
            "4Gf9GEAWqb0ciFMAX/5e6EF6+D33edupBFZqqOw8SvPrd6/DxTmtvrkw2InAzxrOTHDelSFHNl0RNREX6ahTYbU+94" +
            "YFuanB66I04APepecZGoytKq+Yx5wFUFpQfLshGuKkzAC8GaWxZItt4a0C5eKpYb+aTfJGByKYHOc9kBsNzISqsKQ6" +
            "oqT7Og3HlefOZm7CkHrKXUrXOUdMKth6kZ6t0uoPEvz3qSPF/ULp4nr6CDe2xqDEs3DPwkRW8gn7UfIcUaPtOc/h79" +
            "4TJcmz6yjtQIUojRyHzHH7Rplun7ie5KdXuRfHLJOLB59PTJwFTJ0XPTPPbtNPIQoUofNQ0qzEfEDPpWbJARVpcnT8" +
            "4KKwxehBPoGH1z38ebbwzsEM9xfK89tRtiwdHZLngbG6QTC0M8IHDcCDluW7FTRKMq3AfN8yRL/XVRpDqspOCqsICX" +
            "9yyPo6vf6iwbGzh3fT7V1f+dB1c6OzJJGZr9m8l3HtK0VKgPNhnO3C4ZoX7BcspNE/wuOC9JdKASbAg9XdRS7nVo9R" +
            "3mwbnF17u0+Y9Nk3JxHIhrfCW9o90/oYzhnb4Vpu3uCFtr5Z/aSOzfWDoW04YKOo10EO7KJOui/k46LONDF/QbYRsr" +
            "BLDgIk+0GaKOwXfOSlkmckecsHRCbnKoFRWezZepJQJWf7R/noCcuS8J/lLf1pC3c4bxpKtDAVZVwzOb7Zi2qWqb+P" +
            "QSL0rvs4QiOQB6VNCkM5gtpLywBsc21nN+ISpDvWgWmVwLrD3OLnvvWBl4gFGhgJZYhcZrqcveKgMH2rmkIlodouE+" +
            "GEhfnqaRl1ufA3GsZ0+EubxsVjIs43ubuL4m9C8cbB/HTw+b5IWjOCHpzxtt7+GBtTni720PUlb5Q1KkOE/1S7NCH3" +
            "ZzHWXg3ReD1ifqX4V24q6k+q+Yf3CfZ93f/iFCGW+l5i0YM47Q2aT0jzaZT0yYHO2L+fHFNBhUuRHVJmcA2VbUnKBB" +
            "zfUGUvtmi9jyDF3jof5E5AmWtjqsmIVxeo7eEWZop5MZFZ5eRnX2lJmbDGBTIyTpWMqRmXMkYZJ9NqAjvCObcSiwcd" +
            "CDqM+oKWTKYS+7o07W92roGVGl6vfdwzgcsggW+gLUpAptzZYyGV5C65zZchcCIbRpav2I76dHH9dl96s5+MgDPeJH" +
            "fGtoFxxM60dkurXv8U3EJMXbNW0TmXXeD+QEY7f3EJmGtAJyd0ujNjGIyCfesl3SxaTQ5lxU2E27SAaLMMkA9wqYDF" +
            "JhthYbP9Z2uqGJT3nzQbk7gUb0WeIuhb9WYfx1Mpjvld1UUAomwgiCdsgHMKFVF9o2lV1J+dKeJ8BczxYlIh3LUkQV" +
            "Y5H6oIy8o9Q3p4JRberNKTXkrG7uqRLLAuC5OEBKToefU70Qo5i2eqXiycrcryV0LFTAV13Oxv7loR8XSY0DEDRUbw" +
            "TP1KwMqJaU77W59Xc5QikYdT4ABjL3CvftNAtNuNkkw7eBZsgrEjrn8zJvCsUsCyGHtt8o8vfxOLDu3BI+po1bc5IR" +
            "0WnFkX+O9FfaBTJe8qNEwH8cKDHGrtTQK7tN3x1TmxDRAdR4QyAdvvscQgeOnIa9rHizp14WQEyzvwBtGg+saGuVnu" +
            "9AMOSgHEknfiR/CcKMxPurQZFsIhxljXhj69tjRAlCYjI00/IeZML9+JOwNn9KUxJldSrorq54AUy6VtTpBayNRyfi" +
            "jOTIxUZ8ipcTAaJwKpe2lW81bE81xBjifuzl15qqF+US8WlNxyaAvwRtODqtboBOTpkVx/HWvskcOa0O/XtPK+QhIt" +
            "FCKjpOXh3sVUunrJEbgM0i4muYpqqZucz8JpN2IM/dxL/SScTZqQxn8FPrIIqXPlm6hbjDjJ905zSt+6lBnea+e+8d" +
            "KzSsEhOBofQwKAWYK2c6NeBv+07w9K+TMOsXzlruy3AF+UHmqs4djE/l4tQH1mV8JKi0CqkP/tlfnn2p4Ei/nLnbpy" +
            "TpiVAaPQVzbt9e3lmnKE7GRTzBe2EjAivyNYh879Me+BQ2EhtZYcKqrlRMB7MTiB3vDb85TPlAzIO45oZRYIWVpm86" +
            "Qc0aNQ+/Gy5ZthQDXP+DKQeJIDv+qvUMbx1coToNY0OdvcYkC5BRmy0vkphzpx8dn3kR8GS1wRLVObEvT+v7kXx05K" +
            "sjvR75dmYeEaxVCKRbX6/k9JdvYTu9X8M8Coy/LrkEr4Acv4sfP/qzDm4/4C+My6vvYaLt+ehdKGfRYLxAHFTKZ8/6" +
            "lZ6SE0cmGz7Wn7Y5ZbTX2jTx5Q4y/wTw1mHmWjQpy7AUXF3Kt2tLyFksDFYKQ0OZ9WN2mPLHDjcobvG/xmbBDd26Y7" +
            "IsFTlPHQRWOfgVPSe/DjGNym2fPcoJJixFwp7u4zQdY80aKonR9XdKuvu2rmqOs79xRF53R/qQ1lps298VhmB2Z31d" +
            "Ffs45T0CkLeWxnwr8kwMY7dGl0QgZBWFBa9jJ1XOCADRY+dsh7Qhl8PZc0QDg8Ccnm5KSQr8CZPxZHRy7CJLML+5hq" +
            "hTQNZusrwdXnRRTOGqPSCOyq7TMsZepemUquIhsmznp/bZzhvDyTPxDUJqq9+ks5jDIw0xxoMf4sDO3JBuWaLCSe4H" +
            "fMznuYhHQIc2P9yl/hLjXwu35Bk07VVJN0UpTA8g0ICcYUd5F4DiAKiI0IJ1XQ3yuwWZpc8J9XLQ5pT2SacN7XZbPg" +
            "v/K7j4Gm2YBXA594LJGjE2daivt6T3VLTJlHAgJmRPvvThCezLN111diRZKvfUo2GFWq09PV5886sBKsA3MuqpKTze" +
            "pntyPq8VnlMzV2B1M6xEnkZvEyxMthpTGyQYmlN42l7a40AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAABQgOFBgd\"" +
            ",\"suite\":\"nox-pqe-v1.1:MLKEM768/MLDSA65/HKDF-SHA256/AESKW/AES-256-GCM\",\"v\":2,\"wrappedFileK" +
            "ey\":\"lYBMt1OvcJxiq06btC/cZIh4SiviBQRHHzJT0JAnOpdNGRhJ+kr9jg==\",\"wrappedMldsaPriv\":\"rANIYtK" +
            "uJjXATA5MU2Qucp08V9WAxyzDsNYVwi8FIEi1RDLGHiVcccHvOKtbIj4hlMQ2DSo4MmDeTk8t6uLNhVCULUlBZN65B" +
            "e93jfUY/2cTtjHedPUS159Kc1YYdWPQxTEJap5FlIeQ8xkXoONi64warhksF97oHJvVafHIeSqNnmBlQasRMXDNgJF" +
            "OsyCcdHkFH8DBrxDBFX08KnWxVQOzjIKUmM75ONrZSD471FNkqb9jUjZnTcNebJLOB9eNBdjZ0WAyFaVUZ3+CrhpiO" +
            "TwVM7sPY+1XIhjVegV/a0pZuZXkIXPtAIhNc8aLOcnTMl+idh06hLeRgSWmVHgXTWg1cytzlfLPHQW5RbqyS8BBcju" +
            "kAJKBpWS1b3zSCnlv6uyLwS26sspVL7jD1hBitZmQliHws1oHVrkxmeBQLAzStp999jqo48bMgs3878Crn32HGgGLD" +
            "MkIk4MYwtiM794Wghi/zQPEnUu6hdT75oaHqKcLSYcfnPoCG2sJ07Iu/uyv8lSJrILrpuCR03KzYpqjA6+pzOUOaQS" +
            "4vQU0+OVackKI66BJymZOOFiGSqhwdA0jmIVFEGiNhGU8Uf65uYPhanPn+fUHH7MB8j1+GFjmsn+hzi6WSgGXowBCL" +
            "4GSWjVKWVMPoNBUrTc6nC0STOai2QMeyQZslgMlldQRRuYDDEedV5cd7V3RHeAxSUZdCa0GE9SbzoeEF2rcaSFcqyu" +
            "1wF5+6VNUU51fsgiarQ5shxpZOWNZzWR036kbw/ayP3qt//qaq0BOuVTAPpuBFsV+7k4iLYDy9hye/98QyWwF4OlwG" +
            "UndWwtskkd/9AQE0IMbcQwPvYqkiX5h7uejUyMpGar7ew1JaegfznAnIrUgIQ8hokfkyRh52ZywIMMz59PNTtk9F8D" +
            "BzhhXknuUNoAo1mZcwchv39P/7qUcvV0o2VD6yPfGTo+MghX/0Vkgs/c/y/23pAYICE/j5YPRsHwi1O29q5b2rJvUp" +
            "xacLNNd5+CZb+UEKLC3pMDu+IaaTeapTgcIYcrpR/9QSQOoIdN1Mezero7AXni8uFf/Ls7yj6lpPeXjZXeOVBlfefx" +
            "/ddQ7Bhc6OlvZ0mTm5ENAE8L+4NR0U3y0ZtPrkEhkLSqMr1AVgpw3dnHrGGQaj4uDd84s8djV6LEb3OvFUy/EfGQzk" +
            "TK92X7QkC3nGkJ1+tiNHQvLjDxaQNwHWb7PB5RdIYc150RZZpVGuNcNlcZOQ1GOZQHP4hOQbhR/3peWJv5MDLxvgXT" +
            "V5mJG+hMqzeVgM3w6thRjQlfpOoUCiJtUhDWgNayZ8aNKruBDFN/Wg8Ccg9Y5VQhP+6tJN52Z8tfFJdT+BOLeAS9Aw" +
            "w1IZZ5aBjM1QehA2Qibc36F6GVH2qATGNUZtz9L021GHEIKsSw3zXh0JzQ80ynsSJa4eA2OnNlkIASN5OrX+60mKdo" +
            "4GhfKoryPr2XJQiAifyKRIc8gJREFfH6BscmOkhbD+80h3mYiMcRuu5i+ImmGJRGrTxgXvXHaf+drURiN80jXq+TBE" +
            "sYfjT+t4naOjy9bq9SEQNCiwspJ3u8poAMvQkDhEzsHTPFr5BeQ9fpky2rGYBK5vdlLTtJZA9vgTIULit1xy34xESX" +
            "RhzR9uk/9kc93hxcGTFGrLZ33EGpCrZULpb8oO1qwZ6xmtp/gukC/yfFZMBZ5idns9ghKwU5TaqnHpUdu06SeTyhX8" +
            "g8IgIJxJyqlzcc85ms+Aq4gpei+p68uf4PYuNmFJcTmX4IYytuPyfmEpE0zSxQzy7ebfTVAXZtIRQH1MUWhGl/fok9" +
            "mHrbgj3aD66LGUoHXX5WQ/RuysXOdjQGNZWVE2PqND7fPIPsk6VElP5TXYLlG6VIu7BNZagB2c5dbNgDiwbC5uZj+6" +
            "TqXuBAHKyqKRp6mkHYMZCtVOx8Ms+t3jCctH9zyrESB74aY53Mb5o5d81UNqGTJ42CN6Mj/HbQ+UVim0tis9JMGuRK" +
            "U6eKtMFhFMH+16uNowsvyp1o7QGsOKrvWf8+RqR8bCDoepUgFqZvtek6BgAZ3WZ2x+1v6BHwWTOVdKi6jnr3QgBSpY" +
            "ytLc4McmSXSm+BVKbIQ6VnLKfu0qJ2F5G9YELdvuUOICIZioEmxoFYXwq/5LDgpof3SoNj8/Mzacca+zcQB0U10jBO" +
            "T7Wf35TdZOq/tD7koSMm9or4nKuG499K3PJdpX3aB9JwgNvnS8lWBKrwCNsuCXdp7q6gBKERFUqSZLocaztOsZnBqy" +
            "iYb198mWVcghQ2YN+r7zyAWVOx2j3F5Uibs1KHZfuoH5qCNsUVlkyPHYp+9hzFKHLTY17KAqbYu1Q87vtoCyC7Il0C" +
            "QUbO3eIBANR9u7c2sWf8sSzInSOTb2KuBVmaY5mfQRBI4VJ5fgMlJyGMuxZ09NNabCDASaia6sYLW+bq8tNdvAxpaE" +
            "/UmLOFsEHd221f1lNDmz/r1jFvpBoOM6ndrDJKssQq50zCp80NhLJ9D9JMutJVek6dRE2e8S38BpXCIgbo4Jj8jwzV" +
            "6Es28X57jqhEMfQsOPrjHsYNT3+nm9LgNfEFgFXGXUYJuyfkTJE0tWFONhT5GlIwxf/3kxT0gxh7IJyTpfnkpL4yZC" +
            "o+9LhiU8am+/xZjH0gFyIo61GPYW6QiMMH1+bKCo2vbh0n7FurFVAEvzYghZUo9RFyOwbq0vhglISCiFsP3ktGRxkF" +
            "ROtNGuFo/nPlyVGf5YkXUlygZH6q1EOtyQWckWlT1/4OLwreiLQixYEK+7GLOzataCpIfuS7oWuiJGV53Wret5VI7l" +
            "jXNfnuXHjqyR5AhUV5JaHeF8lvJQiu+vzK+1nvVb4riyrQ1KXr58ugHpmAZkoJeF1QaEdgyJtNISxItu1im1r2Dzyn" +
            "EtIUTsHm7pikEN3JtyqKSW631Sn+QJBgHY3SVVATRLgJQDcEDgi+IoZ7AO4UFY5NkWQ6kfnoOwB/ip85hkug+BQH2O" +
            "5t/aVvEXpgloShdrJEVFyi2OiY/ojKcK7kbAb30hMzHr4Id+v8q33htpioPnC6e4OjTTo3cYe+KWV73RiB99NF5ojx" +
            "nlD+YA6p35SRQu9vcWojFZ8Exmy3JNYar1SjpAUIHKDPwKtPC52eky+Lr/rCVbQIZzfEzoKONHVwKpS71xKKdPCeTo" +
            "np00OTsLCD5SkjFp/oY94Y7XnBRmvVDOltk8Qna//ja461jWGdywyUK0AmKnHOF4kbovvjhupOKPWejJl2qX6juDuB" +
            "x4vZudR3vkAh5z18hhor+1+CVpjwSspTk1t41RmKuWJbGiZXt8TIE7kq3w2tTD26R9vn1IlF9gfn60qzaqxIxuFpUo" +
            "SzMkwCFUHziVM9bnEanM3ePjFEw9qO5jRdw7bdhz2cp1VLdSa+gYj+IomhD66uidshy551HqMG4wxE0owKd+YW7TY4" +
            "+IVIrQRrueqGbfeZGsqUUYPpWZ7d/OgizMaRMe6MNBZTA6qBitpydhGkrYItnfUNIthrpMRbXf7ePDT5NpG6tQIvku" +
            "nf908+ds9Hr9FZaehojXI065A+2OFQ1y7Ya7gAaaPr1q5nMdErye0tyJOss4sVgs6aA5wcOvZeDDwpcH17LAwhWUYC" +
            "esHanjxRsnJGpkDOAZvzZBcQVt0rVKspKZS14jiJkFrRzdPFTd2zUg2FB1tvz5e9kUadlXon/XHmDjRz6H4Meiz7jR" +
            "0+X72DzZRaizdVHFCcpV0H2ojnOuLe/jXqKIdfhgupuzfXVFooynQeTMYVG+YxSv3Y4Mb8gMeezbDHX/Mch2bSHU2o" +
            "PgvofYMctx3Ck6VfwhnnWiVJ/3hNu7AuMHxCIjiSSWn6qaxGmXH5hn3GV7KugQS3m0orLgG4Qrrk7ETvtWa8HYJquZ" +
            "xAnmfub1kMaTsTZF/ApRFviOJ+RlWv+5EayUguIRuJFgmWkH0T4QSlF2vfu1VtLmDkw0U7DtBvcqjWcn6tthlSR9dR" +
            "tbnt4bbq01zv3CLf6WMXw54eUmfXVeyouikditEe2H21Tl45Bql78WpD9i3HroA4XE2otCGZMeYjMf7vCJUo8/AC1v" +
            "njy49pYbyZDFPZxLn3JhgZ1hQi/qwbNstXWSDXAX4BLZU1XiJ3IuQNYMf64UKOjCvHMGfMAkYfjbYCF3kKbUU82Vq4" +
            "Emih6OnzwcuyqlY77yQWyAT4sbxLUpwSwO6svc2pgGoqHFdnUPdmdV6MWsYmPP/+yBR9TrIBEdpRCnDX9VCeetntP4" +
            "ixIRqHhZ63JYP7U4RnYhD5xJs2UJ/evjFt/XxIEQJe/iOj6sl5dej++d0kM3csDAP77/YOb5yOT2FkA83u3l66DidO" +
            "3cLLGc2UFGfOO8vUE6IPZytDerGMiGLVwJ+/1VvdvW4rqAIcaeD/OqYxHAecoRLE/PEHkbu+iqg8HDWxbQUnDDR4eq" +
            "8rmHXhAvSqSw1p79xRY0X44ZUDC+cn+SgIlb66xKCaSVMYDGsf2IpE/2LMMVa3rW2CulAAqIObaulPFXRCBYN5scXc" +
            "cKo+c3+Pe44GeRMO9VagNZ/aM/ddejiLM9syzUjmC0OEwIC2GXwlBmm3L0d1Ezv3E0+sDZNc5CACBirtDgsugwnRDy" +
            "dzxmRXHJYTyFLaNmaEDtgobU9Rzge3b7W+dyb3715OJWTzQ0YzhXEsPpO/5RzFOXkTSjuNRuQ1izB0iZi2IkUUOegv" +
            "OHdVMOdYKoerHja3V6ew3BG+pNKF6afyNcy9qKvcn0BjvEcHxcbN/aU+2CyFer4pzqdCxY8xwCrNjygpfcLGeSEd6R" +
            "+IfDnIaU/SYBzSTW5QciabQ+ub6A7XKuEOF1X2tC0JbI6zilPNb5+ZP8g5wFe1Kw7OSBdQaJf3/rZ13peaEwEqZYHF" +
            "/mIfIjV50ORPmkMp6F6xqywjY0bSQurnc0wy8S6pkpFDA5oDTlLksCGEInRp5JToh+pYGj+um6ieRKw8CnbZ5b6q3Y" +
            "SlfZ61nWOE6kMKBYJ9r+77XaI9NFuXkrExcKxFddf1bUQh04oXXpUvT09KcbeBaoNu4dH6kBqvrhkd3QmF5i1xGrAa" +
            "Ey207XyFalTIyPsQYTVSfp9Ky4/nLAyQNJvL/QQ9aDufXEmA2+6w7H4NN5i+fteepwhbQx4QoyP+sUFg5G6s2hK+za" +
            "Sxbq3W739Ab0VrR1Ho7byDXWR9Ri1MhtnXBav0SEmqwh67tettdcQvQakUsqnNksaMt9gkIS0LwLEa9eeVBkS5eHWy" +
            "HjCLjLFVB8VF81bu8srA/Y/ijhFj/tI7jprvZOBRpczojNVBNDW8d1H5O+3anHjpuSs1g9/vyyzYyXwCVZOo0pHcq9" +
            "3asYBc8tyEjxxqIhgmW0YPGj1t8AyiIA5E5YFwPs5dbWq+wZzQWiEYKvq4yzpHbXHhGMqk=\",\"wrappedMlkemPriv" +
            "\":\"0aMYhhUMDxxYu/A8iwYbOWN3dmg7EUU60KuH7VgjSA8xPwfQcbOMhL7n2eEADnetR/qo/EqXlpBggqF7PpI6QRf" +
            "FsBv8eaUw5PhJevB5ZJHe88R1KIcKmEkwhTopoNOfN8hhw/YMoACRfniES+Sa/6DLYgUEBGdrr+DSMSd1ChbsK1MFz" +
            "JynKeiID6dwokOTOUyIO1fDLaJjN2An8Buax8P22iniSUlgORoZ2SCW5z9YcOwGh5byGSM4ZFa05nd1PfRLs1lAvF8" +
            "Zyb0zcDrDgCQ18m5BCyUv31ir1B/UMWj7VntsD+uS6CEBXWpZxbn8DoXaAaKulhhnasar/QHxSrytYrR9zAzSXhY2i" +
            "uo950XqSXac5UgSiJERxoMkHdaS3w6ObnbVMLAgQtbe1fpkCrxAsxC8ACNxYHM0IeeS5nIMCr7LNNzbVndefghSRom" +
            "krDXArFnngKftWqs5c8JkkfrcGuBLhxnA6YvWvpsXMG2aDYiSamc4pddZsCaQdhF1iq0rsqFTxT7ofPy+7uiFuyPCc" +
            "0Bl08CqLhGCpmu+Lakf7U2AwrAQsBn5R/cguqdtCpq8CJoXe/98P+I5bowDt59oMHSobTzeTn4UitiDwhVSvYf6IX6" +
            "dIhSxjl2DQMW2aCZRMMChjZNoE+354V2dCznZOUpfcX0OPlb+nFpmF3i96uXF8BbE9/EUuKZRhBvCyx8KP53nb6SwE" +
            "Hh0yJ/KExwD710xdlZHIFVOnBkZ2wXkCcQSFKx9WhM9JZk0go2nhkAYGgzoUfWkPFy9s9RBgyxuzrpVSFBhkphlno4" +
            "ChtbTS6cBrN9q6zzy0b3CSn99nQ+PMQzA/QlpufVN36BohL219/OUOg1LiEzo/eziAoOvCFTrkeBUg1oFwhTrWJU+b" +
            "YLM3jEmHSSTys9RFYxaX5fy/ot9/g7+RFNU32uiKatnG1WBDffL+vv0cqoP1j/hOOkUGpBYOZwlrIXkRWBPU88p3k0" +
            "0s3beEewEIY3Sg7oO4Xe1MPEWzJF+WHFriOSzfltE0TxHo+3KProqD3CvjpKgAi3sCgqocCIiMqBwxy+B0VAd4gcQx" +
            "tEQPUu4vyD+EitddJOZyBn8jV5Euh4wSZo1uQ1Q7FXgw4xTYECxLwGiC5T7A3X4vHgMU83w6T321oxHYpo1G4RT1QD" +
            "t8Z0/C2Mo2hW+bHbSXtnqgvs2bC6TRqguJNUqOdpGWugGOwGVFB1kQL95KjBRdoYVhyZNGdVPpm/dAr8kKKO8gugA3" +
            "aDglsKYstiyU0bX0TiHwIBazixTWrSdC2D6TkWKvAT8dfFcq12KC8Fhyh1kw8pR1PHq5Bw55YhZqDaS1vc0D0sK5lW" +
            "j4OH9Hd9pL77l7k2K3Np7bCJXqvHnOc19uGH/KFpYhvXDp8xvruKaaTNXvWlKC4H00Wv/VQM8YmoGZLqfhijqwVi94" +
            "i38mqQYdAgVZFOwd68y/ippV1Y/V3sbMC7tHVD3TtGjhrJCPTchGtdGb84ul7plKOwd4hgqKQKQS486g+uKrzSJTD9" +
            "J5SgsEc366vF/L13mP8B9FkzA+aC6zJMkJ+vBuWIJd2gKypoYFs5FJOYiRuQv/QAyze1LJgCFlz/7F61kAWMIoqXU0" +
            "I4IYyDvgzYXX6SDAzEL8NpQYOha1DSAX58b6W6Sx1+4ugEO/prHzMXFoZJeqhI8sqLH1tE851Sg/OT2vkdIRxZk24W" +
            "NV28NXNS03FmflOF/VjTFyHP2/eOhSOeGxcwC8mljz75vfQzPNrZuTL1nE1uiF/UAhZsOjDmE8OEQnj7ueQnVYhNjG" +
            "5F1GqVvBujp/V7dU9n3vD10EipfOEcjMb17cOPzjSxNRMc6oN7XsLLVQp/shuXKNh7BgO4W2EcyJ5yXhWWCOnV7lkI" +
            "b/11bPJ0z0RNGBwUvxxEfS3m1K7uqnvDR6t+g/QSarFLII0CnfRhVe23bIHc7FVacf4Q9CCoUwgMXg1W8Tm0mXoPEC" +
            "5A0HVCWCAiU1zAvXVEO8YTMwuRmEFdhrT6QjPV9IwvXzOaSXWKutWv9ZO3E+1AfFYtWBAVDsi6jwZA1NvNbxDja5ZJ" +
            "5omS2QrD6AUVVMCDFCXacc4zbokj4jKBgqDj5lgcouriZw5lbX2qpEUmAQ2ICLjkQvZNNwLCsUq9J+H9uG6q+iER0n" +
            "OwHqfbxZ1P7Ytd8oAsqHmnBZflWVDj4F5lnAY9q3oVeH6thdTPDxydlPUd87x+dVEgOj3dBnePfBU1gwPY1VI2Sh+A" +
            "Mmf7EUBliTNHMOrkZ1AivEWWN9LXJKxxo9wZVeanfsz0dDGxt0fnONUAjgCyzStRxV1XdK8mVR+MprktPyR9a7G1FC" +
            "ai5ZcPP44YC1ViZIk/8jFflqqXEewpRlzqoLfRPkkVXnpqhA5ueUT/BBPxQg7CLCl7IKFWgXwS/G6qJwSds/flZy9e" +
            "gUpr2T+3ozPDGjxlNpGp8j3e8pjRwN0azn/wkXyytBoWZT7TCa3w5/gE6UoDPI0gO6z9DXMtCwvmai/AVSAkAcYNDC" +
            "kpysB2WJUEUAek3GV7sREiF9yaNvdHtRMJpkuy2RFNWxDrxwwO7Xcxf0Gbbi/29p+FaPPA7GXrt1vqrWgCRnewvGma" +
            "2U3pcqcas92VtOca9XoU3zmCMXfWG5Pgs/wy8/iuD+qe2fvccHc1g+5ys/lugmn9szehnayhxbEZxkvtt12JbO4VbN" +
            "74PEwkYawLwPFQMdDMJnGb27gObXmNl7qCv/xDYnVKx7G5tzC/9yd/nv92BL0SFEHgVb7GDu/XJ2l0A9t1t5PXUVlM" +
            "w7fr8WMrVwgtWIcrf8ur00xPiIbd9buYSwc0IKKPTlpC5RVCUfkoYk2FtRuhQbRynxoXBaK48TEuQs3pIlSj7ODaRn" +
            "6Ilrg2MqK7st1mdf1HPBfoAToYALAgpD6rDX1tpQrvCVCRu91zJmSX1Ltr/s/rfSSrsMOGqTdpxkCtypFNNiNpV4NX" +
            "O0+PyUVKX0USwIV0oHvq7l13wk/m9SL5dPuvscO2tR44xwXeF8CRTcGxPFXvemQ2NeZCJu8aoR3V5djP3ZxdM3+kbV" +
            "0EPHAS+bxgSdl/vd7wbzreDxi4TjhCZHXmSTPYIiu27nh4Yib+G7PguqXPpodD6efP0CHmVokhURLuRNEbArUwOBhg" +
            "V9q4i6jsB+ywnXPtPXx+Fe0qwzUdV4p7MMe4+9uvoOZRTSeX/ug2fWj6t0RS14a8=\"}"
}
